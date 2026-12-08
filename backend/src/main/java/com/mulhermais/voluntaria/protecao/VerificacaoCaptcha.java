package com.mulhermais.voluntaria.protecao;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ServiceUnavailableException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.config.MulherMaisProperties.Captcha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Confere o token do Cloudflare Turnstile ("não sou um robô") enviado pelo formulário.
 * Só fica ativo quando {@code mulhermais.captcha.turnstile-segredo} está preenchido; nesse caso,
 * sem token válido o cadastro é recusado (se o serviço da Cloudflare não responder, também).
 */
@Component
public class VerificacaoCaptcha {

    private static final Logger log = LoggerFactory.getLogger(VerificacaoCaptcha.class);

    private final MulherMaisProperties props;
    private final RestClient.Builder builder;
    private final boolean aplicarTempoLimite;

    @Autowired
    public VerificacaoCaptcha(MulherMaisProperties props) {
        this(props, RestClient.builder(), true);
    }

    /** Usado nos testes para ligar um servidor HTTP simulado. */
    VerificacaoCaptcha(MulherMaisProperties props, RestClient.Builder builder) {
        this(props, builder, false);
    }

    private VerificacaoCaptcha(MulherMaisProperties props, RestClient.Builder builder, boolean aplicarTempoLimite) {
        this.props = props;
        this.builder = builder;
        this.aplicarTempoLimite = aplicarTempoLimite;
    }

    public boolean isAtiva() {
        String segredo = props.getCaptcha().getTurnstileSegredo();
        return segredo != null && !segredo.isBlank();
    }

    /** Chave pública para o site mostrar o widget; vazia quando a verificação está desligada. */
    public String chavePublica() {
        return isAtiva() ? props.getCaptcha().getTurnstileSiteKey() : "";
    }

    public void verificar(String token, String ip) {
        if (!isAtiva()) {
            return;
        }
        if (token == null || token.isBlank()) {
            throw new InvalidInputException("Confirme que você não é um robô antes de enviar.");
        }
        Captcha cfg = props.getCaptcha();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", cfg.getTurnstileSegredo());
        form.add("response", token);
        if (ip != null && !ip.isBlank()) {
            form.add("remoteip", ip);
        }
        Map<?, ?> resposta;
        try {
            resposta = cliente(cfg).post().uri(cfg.getUrlVerificacao())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientException e) {
            log.warn("Verificação do captcha indisponível: {}", e.getMessage());
            throw new ServiceUnavailableException(
                    "Não foi possível verificar que você não é um robô agora. Tente de novo em instantes.");
        }
        if (resposta == null || !Boolean.TRUE.equals(resposta.get("success"))) {
            log.info("Captcha recusado: {}", resposta == null ? "sem resposta" : resposta.get("error-codes"));
            throw new InvalidInputException("A verificação \"não sou um robô\" falhou ou expirou. Tente de novo.");
        }
    }

    private RestClient cliente(Captcha cfg) {
        if (!aplicarTempoLimite) {
            return builder.build();
        }
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(cfg.getTimeout());
        fabrica.setReadTimeout(cfg.getTimeout());
        return builder.clone().requestFactory(fabrica).build();
    }
}
