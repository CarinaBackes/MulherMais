package com.mulhermais.chatbot.dto;

import com.mulhermais.chatbot.model.Step;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Próximo passo da conversa: o que mostrar e que tipo de resposta esperar")
public record ChatbotResponseDTO(
        @Schema(description = "Identificador da conversa; reenvie em /process", example = "3f1c2b8e-5d4a-4c1e-9a7b-0e6d2f8a1b34")
        String sessionId,
        @Schema(description = "Etapa atual do fluxo")
        Step step,
        @Schema(description = "O que a tela deve apresentar: OPTION = botões, TEXT = campo de texto, NONE = nada (fim)")
        InputType inputType,
        @Schema(description = "Texto a ser exibido à usuária", example = "No que podemos ajudar?")
        String message,
        @Schema(description = "Botões a exibir (preenchido quando inputType = OPTION; senão, lista vazia)")
        List<OptionDTO> options,
        @Schema(description = "Voluntárias e entidades encontradas (apenas no resultado final; senão, lista vazia)")
        List<VolunteerDTO> volunteers,
        @Schema(description = "Links úteis a exibir junto da mensagem (pode ser vazio)")
        List<LinkDTO> links,
        @Schema(description = "true quando o fluxo terminou. Para recomeçar, chame GET /start", example = "false")
        boolean finished) {
}
