package com.mulhermais.voluntaria.validacao;

import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.config.MulherMaisProperties.ConsultaConselho;
import com.mulhermais.voluntaria.Conselho;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Consulta um endpoint JSON configurado por conselho em {@code mulhermais.validacao.<CONSELHO>}.
 *
 * <p>As páginas públicas do CFP, do CFM e da OAB são feitas para pessoas (têm captcha) e não
 * oferecem API aberta. Quando a equipe conseguir acesso a uma API ou serviço de consulta
 * (convênio com o conselho, webservice com chave, etc.), basta configurar a URL e os campos
 * da resposta aqui. Sem configuração, o registro fica PENDENTE para conferência manual.</p>
 */
@Component
public class HttpConsultaConselhoClient implements ConsultaConselhoClient {

    private static final Logger log = LoggerFactory.getLogger(HttpConsultaConselhoClient.class);

    private final MulherMaisProperties props;
    private final RestClient.Builder builder;
    /** Em produção cada consulta usa o tempo limite do seu conselho; nos testes, o builder simulado. */
    private final boolean aplicarTempoLimite;

    @Autowired
    public HttpConsultaConselhoClient(MulherMaisProperties props) {
        this(props, RestClient.builder(), true);
    }

    /** Usado nos testes para ligar um servidor HTTP simulado. */
    HttpConsultaConselhoClient(MulherMaisProperties props, RestClient.Builder builder) {
        this(props, builder, false);
    }

    private HttpConsultaConselhoClient(MulherMaisProperties props, RestClient.Builder builder,
                                       boolean aplicarTempoLimite) {
        this.props = props;
        this.builder = builder;
        this.aplicarTempoLimite = aplicarTempoLimite;
    }

    @Override
    public ResultadoConsulta consultar(Conselho conselho, String numero, String uf) {
        ConsultaConselho cfg = props.getValidacao().get(conselho);
        if (cfg == null || cfg.getUrl() == null || cfg.getUrl().isBlank()) {
            return ResultadoConsulta.indisponivel("Consulta automática " + conselho.comPreposicao()
                    + " não configurada: conferir manualmente em " + conselho.getUrlConsulta());
        }
        String url = cfg.getUrl()
                .replace("{numero}", URLEncoder.encode(numero, StandardCharsets.UTF_8))
                .replace("{uf}", URLEncoder.encode(uf, StandardCharsets.UTF_8));
        try {
            Map<?, ?> corpo = cliente(cfg).get().uri(url)
                    .accept(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        if (cfg.getAutorizacao() != null && !cfg.getAutorizacao().isBlank()) {
                            h.set(HttpHeaders.AUTHORIZATION, cfg.getAutorizacao());
                        }
                    })
                    .retrieve()
                    .body(Map.class);
            return interpretar(corpo, cfg);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return ResultadoConsulta.naoEncontrado();
            }
            log.warn("Consulta ao {} recusou a requisição: {}", conselho, e.getStatusCode());
            return ResultadoConsulta.indisponivel("Consulta " + conselho.comPreposicao() + " recusou a requisição ("
                    + e.getStatusCode().value() + ").");
        } catch (RestClientException e) {
            log.warn("Consulta ao {} indisponível: {}", conselho, e.getMessage());
            return ResultadoConsulta.indisponivel("Consulta " + conselho.comPreposicao() + " indisponível no momento.");
        }
    }

    private RestClient cliente(ConsultaConselho cfg) {
        if (!aplicarTempoLimite) {
            return builder.build();
        }
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(cfg.getTimeout());
        fabrica.setReadTimeout(cfg.getTimeout());
        return builder.clone().requestFactory(fabrica).build();
    }

    static ResultadoConsulta interpretar(Map<?, ?> corpo, ConsultaConselho cfg) {
        Object nome = ler(corpo, cfg.getCampoNome());
        if (corpo == null || nome == null || nome.toString().isBlank()) {
            return ResultadoConsulta.naoEncontrado();
        }
        Object situacao = ler(corpo, cfg.getCampoSituacao());
        String sit = situacao == null ? "" : situacao.toString().trim();
        boolean ativo = cfg.getSituacoesAtivas().stream()
                .anyMatch(s -> s.trim().toUpperCase(Locale.ROOT).equals(sit.toUpperCase(Locale.ROOT)));
        return ResultadoConsulta.encontrado(nome.toString().trim(), sit.isEmpty() ? null : sit, ativo);
    }

    /** Lê "a.b.c" num JSON já convertido em Map; se o valor for uma lista, usa o primeiro item. */
    static Object ler(Object atual, String caminho) {
        if (caminho == null || caminho.isBlank()) {
            return null;
        }
        for (String parte : caminho.split("\\.")) {
            if (atual instanceof List<?> lista) {
                atual = lista.isEmpty() ? null : lista.get(0);
            }
            if (!(atual instanceof Map<?, ?> mapa)) {
                return null;
            }
            atual = mapa.get(parte);
        }
        if (atual instanceof List<?> lista) {
            atual = lista.isEmpty() ? null : lista.get(0);
        }
        return atual;
    }
}
