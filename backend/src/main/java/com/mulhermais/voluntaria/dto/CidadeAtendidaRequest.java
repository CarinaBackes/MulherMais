package com.mulhermais.voluntaria.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Cidade onde a voluntária atende presencialmente")
public record CidadeAtendidaRequest(
        @Schema(example = "RS") @NotBlank(message = "Informe a UF da cidade atendida.")
        @Pattern(regexp = "[A-Za-z]{2}", message = "UF da cidade atendida inválida.") String uf,
        @Schema(example = "Porto Alegre") @NotBlank(message = "Informe o nome da cidade atendida.")
        @Size(max = 300, message = "Nome de cidade muito longo.") String cidade) {
}
