package com.mulhermais.contato.dto;

import com.mulhermais.contato.StatusEnvio;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Pedido confirmado: a usuária envia a mensagem do próprio e-mail, com estes dados")
public record EnvioResponse(
        StatusEnvio status,
        String mensagem,
        @Schema(description = "E-mail da voluntária (destinatário)") String para,
        String assunto,
        String corpo) {
}
