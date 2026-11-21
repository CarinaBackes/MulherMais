package com.mulhermais.chatbot.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Voluntária ou entidade de apoio")
public record VolunteerDTO(
        @Schema(description = "Nome") String name,
        @Schema(description = "Descrição do atendimento") String description,
        @Schema(description = "E-mail de contato") String email,
        @Schema(description = "Telefone de contato") String phone,
        @Schema(description = "Cidade de atuação (pode ser nula no atendimento online)", nullable = true) String city) {
}
