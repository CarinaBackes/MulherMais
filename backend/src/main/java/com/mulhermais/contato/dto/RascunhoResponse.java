package com.mulhermais.contato.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "E-mail redigido para a usuária ler e confirmar. Reenvie tudo em /envio.")
public record RascunhoResponse(
        Integer voluntariaId,
        String nomeVoluntaria,
        @Schema(description = "E-mail da voluntária, para onde a usuária vai enviar") String emailVoluntaria,
        String contato,
        String assunto,
        String corpo,
        @Schema(description = "true quando o texto foi redigido pela IA; false = texto padrão") boolean redigidoPorIa,
        Instant expiraEm,
        @Schema(description = "Assinatura do rascunho; garante que o texto confirmado é o mesmo exibido") String token) {
}
