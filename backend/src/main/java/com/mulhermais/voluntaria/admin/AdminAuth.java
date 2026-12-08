package com.mulhermais.voluntaria.admin;

import com.mulhermais.common.ForbiddenException;
import com.mulhermais.common.TooManyRequestsException;
import com.mulhermais.config.MulherMaisProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Exige a chave de uma pessoa da equipe (cabeçalho X-Admin-Token) em /api/v1/admin/**.
 * Guarda o nome dela na requisição (atributo {@link #ADMINISTRADOR}) para registrar quem fez cada ação.
 * Depois de {@code maxTentativas} chaves erradas, o endereço IP fica bloqueado por {@code bloqueio}.
 */
@Component
public class AdminAuth implements HandlerInterceptor {

    public static final String HEADER = "X-Admin-Token";
    /** Atributo da requisição com o nome da pessoa da equipe. */
    public static final String ADMINISTRADOR = "mulhermais.administrador";

    private static final Logger log = LoggerFactory.getLogger(AdminAuth.class);

    /** Erros recentes de um endereço IP e até quando ele está bloqueado. */
    private static final class Tentativas {
        int erros;
        Instant primeiroErro;
        Instant bloqueadoAte;
    }

    private final Administradores administradores;
    private final MulherMaisProperties props;
    private final Map<String, Tentativas> porIp = new ConcurrentHashMap<>();

    public AdminAuth(Administradores administradores, MulherMaisProperties props) {
        this.administradores = administradores;
        this.props = props;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true; // pré-requisição CORS
        }
        String nome = verificar(request.getHeader(HEADER), request.getRemoteAddr());
        request.setAttribute(ADMINISTRADOR, nome);
        return true;
    }

    /** @return nome da pessoa da equipe dona da chave */
    String verificar(String chave, String ip) {
        if (!administradores.isConfigurado()) {
            throw new ForbiddenException("Painel da equipe desativado: defina ADMIN_TOKENS no servidor.");
        }
        String origem = ip == null ? "?" : ip;
        Instant agora = Instant.now();
        Tentativas t = porIp.get(origem);
        if (t != null && t.bloqueadoAte != null && agora.isBefore(t.bloqueadoAte)) {
            // Bloqueado: nem a chave certa entra, para ninguém continuar tentando.
            long minutos = Math.max(1, Duration.between(agora, t.bloqueadoAte).toMinutes() + 1);
            throw new TooManyRequestsException("Muitas tentativas com chave errada. Tente de novo em "
                    + minutos + (minutos == 1 ? " minuto." : " minutos."));
        }

        var nome = administradores.identificar(chave);
        if (nome.isPresent()) {
            porIp.remove(origem);
            return nome.get();
        }
        registrarErro(origem, agora);
        throw new ForbiddenException("Chave da equipe inválida.");
    }

    private void registrarErro(String ip, Instant agora) {
        Duration janela = props.getAdmin().getBloqueio();
        int max = props.getAdmin().getMaxTentativas();
        porIp.compute(ip, (k, atual) -> {
            Tentativas t = atual;
            if (t == null || t.primeiroErro == null || t.primeiroErro.plus(janela).isBefore(agora)) {
                t = new Tentativas();
                t.primeiroErro = agora;
            }
            t.erros++;
            if (t.erros >= max) {
                t.bloqueadoAte = agora.plus(janela);
                t.erros = 0;
                t.primeiroErro = null;
                log.warn("Painel da equipe: endereço {} bloqueado por {} min após {} chaves erradas.",
                        ip, janela.toMinutes(), max);
            }
            return t;
        });
        if (porIp.size() > 10_000) {
            porIp.entrySet().removeIf(e -> e.getValue().bloqueadoAte == null
                    || e.getValue().bloqueadoAte.isBefore(agora));
        }
    }
}
