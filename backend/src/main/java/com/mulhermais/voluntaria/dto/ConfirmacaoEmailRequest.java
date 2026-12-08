package com.mulhermais.voluntaria.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmacaoEmailRequest(
        @Schema(example = "ana@exemplo.org")
        @NotBlank(message = "Informe seu e-mail.") @Email(message = "E-mail inválido.") @Size(max = 300)
        String email,
        @Schema(description = "Código de 6 dígitos recebido por e-mail", example = "123456")
        @NotBlank(message = "Digite o código recebido por e-mail.") @Size(max = 20)
        String codigo) {
}
