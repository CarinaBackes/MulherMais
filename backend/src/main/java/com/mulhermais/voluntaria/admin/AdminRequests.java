package com.mulhermais.voluntaria.admin;

import com.mulhermais.voluntaria.StatusAprovacao;
import com.mulhermais.voluntaria.StatusValidacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AdminRequests {

    private AdminRequests() {
    }

    /** Conferência manual do registro: VALIDADO ou INVALIDO. */
    public record ValidacaoManual(
            @NotNull(message = "Informe o status (VALIDADO ou INVALIDO).") StatusValidacao status,
            @Size(max = 500, message = "Observação muito longa.") String observacao) {
    }

    /** Decisão sobre o cadastro: APROVADO ou REPROVADO. */
    public record Decisao(
            @NotNull(message = "Informe a decisão (APROVADO ou REPROVADO).") StatusAprovacao status,
            @Size(max = 500, message = "Observação muito longa.") String observacao) {
    }
}
