package com.mulhermais.contato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Confirmação da usuária: os mesmos dados do rascunho, sem alteração. */
public record EnvioRequest(
        @NotBlank(message = "sessionId é obrigatório") @Size(max = 36) String sessionId,
        @NotNull(message = "voluntariaId é obrigatório") Integer voluntariaId,
        @NotBlank(message = "contato é obrigatório") @Size(max = 120) String contato,
        @NotBlank(message = "assunto é obrigatório") @Size(max = 200) String assunto,
        @NotBlank(message = "corpo é obrigatório") @Size(max = 4000) String corpo,
        boolean redigidoPorIa,
        @NotBlank(message = "token é obrigatório") @Size(max = 200) String token) {
}
