package com.mulhermais.chatbot.exception;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Formato padrão de erro")
public record ApiError(
        Instant timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String error,
        @Schema(description = "Mensagem que pode ser exibida à usuária", example = "Estado inválido: \"XX\". Informe uma sigla (ex.: SP) ou o nome do Estado.") String message) {
}
