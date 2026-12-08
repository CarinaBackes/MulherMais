package com.mulhermais.contato.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "Pedido de rascunho: \"Quero que uma voluntária entre em contato comigo\"")
public record RascunhoRequest(
        @Schema(description = "sessionId da conversa do chatbot (já finalizada)")
        @NotBlank(message = "sessionId é obrigatório") @Size(max = 36, message = "sessionId inválido") String sessionId,
        @Schema(description = "id da voluntária escolhida na lista do chatbot")
        @NotNull(message = "Escolha a voluntária.") Integer voluntariaId,
        @Schema(description = "Contato seguro: e-mail ou telefone que só a usuária acessa", example = "maria.seguro@email.com")
        @NotBlank(message = "Informe um contato seguro (e-mail ou telefone).")
        @Size(max = 120, message = "Contato muito longo (máximo 120 caracteres).") String contato,
        @Schema(description = "Resumo curto e opcional do que precisa", nullable = true)
        @Size(max = 500, message = "O resumo deve ter no máximo 500 caracteres.") String resumo,
        @Schema(description = "A usuária autoriza incluir o contato (e o resumo) na mensagem à voluntária")
        @AssertTrue(message = "É preciso autorizar o envio dos seus dados à voluntária.") boolean autorizaEnvio) {
}
