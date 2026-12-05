package com.mulhermais.chatbot.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Opção clicável")
public record OptionDTO(
        @Schema(description = "Envie este valor em optionId", example = "3") Integer id,
        @Schema(description = "Texto do botão", example = "Preciso de ajuda psicológica") String label) {
}
