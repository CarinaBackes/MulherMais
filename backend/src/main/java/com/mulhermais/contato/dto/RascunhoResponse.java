package com.mulhermais.contato.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "E-mail redigido para a usuária ler e confirmar. Reenvie tudo em /envio.")
public record RascunhoResponse(
        Integer voluntariaId,
        String nomeVoluntaria,
        String contato,
        String assunto,
        String corpo,
        @Schema(description = "true quando o texto foi redigido pela IA; false = texto padrão") boolean redigidoPorIa,
        Instant expiraEm,
        @Schema(description = "Assinatura do rascunho; garante que o texto enviado é o mesmo exibido") String token) {
}
