package com.mulhermais.chatbot.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Voluntária com registro profissional validado e cadastro aprovado pela equipe")
public record VolunteerDTO(
        @Schema(description = "Identificador; use em /api/v1/contato para pedir contato") Integer id,
        @Schema(description = "Nome") String name,
        @Schema(description = "Descrição do atendimento") String description,
        @Schema(description = "E-mail de contato") String email,
        @Schema(description = "Telefone de contato", nullable = true) String phone,
        @Schema(description = "Cidade de atuação (nula no atendimento online)", nullable = true) String city) {
}
