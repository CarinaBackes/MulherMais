package com.mulhermais.voluntaria.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mulhermais.voluntaria.StatusAprovacao;
import com.mulhermais.voluntaria.StatusValidacao;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CadastroVoluntariaResponse(
        Integer id,
        StatusValidacao statusValidacao,
        StatusAprovacao statusAprovacao,
        String mensagem,
        @Schema(description = "E-mail para onde o código de confirmação foi enviado")
        String email,
        @Schema(description = "false se o e-mail com o código não pôde ser enviado agora (peça reenvio)")
        boolean codigoEnviado,
        @Schema(description = "Validade do código, em minutos")
        long validadeCodigoMinutos,
        @Schema(description = "Só em desenvolvimento (envio de e-mail simulado): o código enviado", nullable = true)
        String codigoTeste) {
}
