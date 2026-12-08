package com.mulhermais.voluntaria.dto;

import com.mulhermais.voluntaria.Area;
import com.mulhermais.voluntaria.Modalidade;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Set;

@Schema(description = "Formulário \"Seja voluntária\". O conselho (CRP, OAB ou CRM) é definido pela área.")
public record CadastroVoluntariaRequest(
        @Schema(description = "Nome completo, como consta no conselho", example = "Ana Clara de Souza")
        @NotBlank(message = "Informe seu nome completo.") @Size(max = 200, message = "Nome muito longo.")
        String nome,
        @Schema(example = "ana@exemplo.org")
        @NotBlank(message = "Informe seu e-mail.") @Email(message = "E-mail inválido.")
        @Size(max = 300, message = "E-mail muito longo.")
        String email,
        @Schema(example = "(51) 99999-0000", nullable = true)
        @Size(max = 30, message = "Telefone muito longo.")
        String telefone,
        @Schema(description = "PSICOLOGICA (CRP), JURIDICA (OAB) ou MEDICA (CRM)")
        @NotNull(message = "Escolha a área de atuação.")
        Area area,
        @Schema(description = "Número do registro. CRP no formato 06/123456", example = "07/12345")
        @NotBlank(message = "Informe o número do registro profissional.")
        @Size(max = 20, message = "Número de registro muito longo.")
        String numeroRegistro,
        @Schema(description = "UF do conselho regional / seccional", example = "RS")
        @NotBlank(message = "Informe a UF do registro.")
        @Pattern(regexp = "[A-Za-z]{2}", message = "UF do registro inválida.")
        String ufRegistro,
        @NotEmpty(message = "Escolha pelo menos uma modalidade de atendimento.")
        Set<Modalidade> modalidades,
        @Schema(description = "Obrigatório quando a modalidade PRESENCIAL é escolhida (até 20 cidades)")
        @Size(max = 20, message = "Informe no máximo 20 cidades.")
        List<@Valid CidadeAtendidaRequest> cidades,
        @Schema(description = "Como você atende (aparece para as usuárias)", nullable = true)
        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String descricao,
        @Schema(description = "Aceite do termo de voluntariado")
        @AssertTrue(message = "É preciso aceitar o termo de voluntariado.")
        boolean aceiteTermo,
        @Schema(description = "Campo invisível no site (armadilha para robôs): deve vir vazio", nullable = true)
        @Size(max = 200)
        String website,
        @Schema(description = "Token do Cloudflare Turnstile, quando a verificação está ligada", nullable = true)
        @Size(max = 4096)
        String captchaToken) {
}
