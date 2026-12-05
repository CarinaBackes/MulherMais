package com.mulhermais.chatbot.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param sessionId   identificador devolvido por {@code /start}
 * @param optionId    opção escolhida (etapas com botões)
 * @param payloadText texto digitado (etapas de UF e cidade)
 */
@Schema(description = "Resposta da usuária. Envie `optionId` OU `payloadText`, conforme o `inputType` da etapa atual.")
public record ChatbotRequestDTO(
        @Schema(description = "Identificador devolvido por GET /start", example = "3f1c2b8e-5d4a-4c1e-9a7b-0e6d2f8a1b34")
        @NotBlank(message = "sessionId é obrigatório") @Size(max = 36, message = "sessionId inválido") String sessionId,
        @Schema(description = "Id da opção escolhida. Use quando inputType = OPTION", example = "3", nullable = true)
        Integer optionId,
        @Schema(description = "Texto digitado (máx. 100 caracteres). Use quando inputType = TEXT (etapas STATE e CITY)",
                example = "SP", nullable = true)
        String payloadText) {
}
