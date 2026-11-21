package com.mulhermais.chatbot.controller;

import com.mulhermais.chatbot.dto.ChatbotRequestDTO;
import com.mulhermais.chatbot.dto.ChatbotResponseDTO;
import com.mulhermais.chatbot.service.ChatbotService;
import com.mulhermais.chatbot.exception.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Chatbot", description = "Fluxo de perguntas e respostas do chatbot")
@RestController
@RequestMapping("/api/v1/chatbot")
public class ChatbotController {

    private final ChatbotService service;

    public ChatbotController(ChatbotService service) {
        this.service = service;
    }

    /**
     * Inicia uma nova conversa.
     * 200: primeira pergunta ("No que podemos ajudar?") com as opções 1 a 4 e o sessionId.
     */
    @Operation(summary = "Inicia uma nova conversa",
            description = "Cria uma sessão e devolve a primeira pergunta (\"No que podemos ajudar?\") com as 4 opções do menu. "
                    + "Guarde o `sessionId` para usar em `/process`.")
    @ApiResponse(responseCode = "200", description = "Primeira pergunta e sessionId")
    @GetMapping("/start")
    public ChatbotResponseDTO start() {
        return service.start();
    }

    /**
     * Processa a resposta da usuária e devolve o próximo passo.
     * 200: próximo passo | 400: opção/texto inválido ou fluxo já encerrado | 404: sessão inexistente.
     */
    @Operation(summary = "Envia a resposta da usuária e recebe o próximo passo",
            description = "Use `optionId` quando o passo anterior tinha `inputType = OPTION` e `payloadText` quando era `TEXT`.")
    @ApiResponse(responseCode = "200", description = "Próximo passo da conversa")
    @ApiResponse(responseCode = "400", description = "Opção ou texto inválido para a etapa atual, ou fluxo já encerrado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "sessionId inexistente",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/process")
    public ChatbotResponseDTO process(@Valid @RequestBody ChatbotRequestDTO request) {
        return service.process(request);
    }
}
