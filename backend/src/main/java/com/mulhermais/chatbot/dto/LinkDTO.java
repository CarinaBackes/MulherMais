package com.mulhermais.chatbot.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Link útil")
public record LinkDTO(
        @Schema(description = "Texto do link", example = "Como registrar um boletim de ocorrência online") String label,
        @Schema(description = "Endereço", example = "https://www.gov.br/mulheres/pt-br/ligue180") String url) {
}
