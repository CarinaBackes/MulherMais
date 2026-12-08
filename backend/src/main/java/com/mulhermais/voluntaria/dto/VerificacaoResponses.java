package com.mulhermais.voluntaria.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/** Respostas das etapas de verificação do cadastro (e-mail e identidade). */
public final class VerificacaoResponses {

    private VerificacaoResponses() {
    }

    public record ConfirmacaoEmail(
            String mensagem,
            @Schema(description = "Chave temporária para baixar o termo e enviar o termo assinado "
                    + "(cabeçalho X-Chave-Acesso)")
            String chaveAcesso,
            boolean identidadeConfirmada) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Reenvio(
            String mensagem,
            @Schema(description = "Só em desenvolvimento (envio de e-mail simulado)", nullable = true)
            String codigoTeste) {
    }

    public record TermoAssinado(boolean identidadeConfirmada, String nomeAssinante, String mensagem) {
    }

    public record ConfigCadastro(
            @Schema(description = "Chave pública do Cloudflare Turnstile; vazia quando a verificação está desligada")
            String captchaSiteKey,
            @Schema(description = "O servidor tem as autoridades certificadoras para conferir o termo assinado")
            boolean assinaturaConfigurada) {
    }
}
