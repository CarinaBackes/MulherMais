package com.mulhermais.contato;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.models.beta.messages.BetaContentBlock;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlock;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.mulhermais.config.MulherMaisProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Gera texto com o Claude (API da Anthropic). Ligado quando ANTHROPIC_API_KEY está definida.
 *
 * <p>Usa o modelo de {@code mulhermais.ia.modelo} com esforço baixo (o e-mail é curto) e
 * fallbacks do lado do servidor: se o modelo recusar o pedido por um falso positivo dos
 * classificadores de segurança, a API tenta de novo em outro modelo.</p>
 */
@Component
public class ClaudeGeradorTexto implements GeradorTextoIa {

    private static final Logger log = LoggerFactory.getLogger(ClaudeGeradorTexto.class);
    private static final String BETA_FALLBACK = "server-side-fallback-2026-07-01";

    private final AnthropicClient client;
    private final String modelo;

    public ClaudeGeradorTexto(MulherMaisProperties props) {
        var ia = props.getIa();
        this.modelo = ia.getModelo();
        this.client = ia.getApiKey() == null || ia.getApiKey().isBlank() ? null
                : AnthropicOkHttpClient.builder()
                        .apiKey(ia.getApiKey())
                        .timeout(ia.getTimeout())
                        .maxRetries(1)
                        .build();
        log.info(client == null
                ? "IA desligada (ANTHROPIC_API_KEY vazia): e-mails às voluntárias usam o texto padrão."
                : "IA ligada para redigir e-mails às voluntárias (modelo " + modelo + ").");
    }

    @Override
    public Optional<String> gerar(String instrucoes, String entrada) {
        if (client == null) {
            return Optional.empty();
        }
        MessageCreateParams params = MessageCreateParams.builder()
                .model(modelo)
                .maxTokens(8000L)
                .system(instrucoes)
                .addUserMessage(entrada)
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
                .addBeta(BETA_FALLBACK)
                .fallbacksDefault()
                .build();
        try {
            BetaMessage resposta = client.beta().messages().create(params);
            BetaStopReason motivo = resposta.stopReason().orElse(null);
            if (BetaStopReason.REFUSAL.equals(motivo)) {
                log.warn("IA recusou redigir o e-mail; usando o texto padrão.");
                return Optional.empty();
            }
            if (!BetaStopReason.END_TURN.equals(motivo)) {
                log.warn("Resposta da IA incompleta (stop_reason={}); usando o texto padrão.", motivo);
                return Optional.empty();
            }
            String texto = resposta.content().stream()
                    .map(BetaContentBlock::text)
                    .flatMap(Optional::stream)
                    .map(BetaTextBlock::text)
                    .collect(Collectors.joining("\n"))
                    .trim();
            return texto.isEmpty() ? Optional.empty() : Optional.of(texto);
        } catch (RateLimitException e) {
            log.warn("IA com limite de uso atingido; usando o texto padrão.");
        } catch (AnthropicServiceException e) {
            log.warn("IA respondeu com erro HTTP {}; usando o texto padrão.", e.statusCode());
        } catch (AnthropicException e) {
            log.warn("Falha ao chamar a IA ({}); usando o texto padrão.", e.getClass().getSimpleName());
        }
        return Optional.empty();
    }

    @PreDestroy
    void fechar() {
        if (client != null) {
            client.close();
        }
    }
}
