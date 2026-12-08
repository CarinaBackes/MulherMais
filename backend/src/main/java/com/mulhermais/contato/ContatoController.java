package com.mulhermais.contato;

import com.mulhermais.common.ApiError;
import com.mulhermais.contato.dto.EnvioRequest;
import com.mulhermais.contato.dto.EnvioResponse;
import com.mulhermais.contato.dto.RascunhoRequest;
import com.mulhermais.contato.dto.RascunhoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Contato", description = "\"Quero que uma voluntária entre em contato comigo\"")
@RestController
@RequestMapping("/api/v1/contato")
public class ContatoController {

    private final ContatoService service;

    public ContatoController(ContatoService service) {
        this.service = service;
    }

    @Operation(summary = "Redige o e-mail para a voluntária (nada é enviado nem salvo)",
            description = "Disponível depois que a conversa termina com a lista de voluntárias. "
                    + "Mostre o assunto e o corpo à usuária e só chame /envio depois que ela confirmar.")
    @ApiResponse(responseCode = "200", description = "Rascunho para confirmação")
    @ApiResponse(responseCode = "400", description = "Dados inválidos ou conversa não finalizada",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/rascunho")
    public RascunhoResponse rascunho(@Valid @RequestBody RascunhoRequest req) {
        return service.rascunho(req);
    }

    @Operation(summary = "Confirma o pedido; a usuária envia o e-mail da própria conta",
            description = "Reenvie exatamente os campos do rascunho. O pedido fica registrado sem o texto, "
                    + "e a resposta traz destinatário, assunto e texto para o site abrir o e-mail da usuária "
                    + "já preenchido. O servidor não envia e-mails.")
    @ApiResponse(responseCode = "200", description = "Pedido registrado; dados para a usuária enviar")
    @ApiResponse(responseCode = "400", description = "Rascunho alterado ou expirado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "429", description = "Limite de pedidos atingido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/envio")
    public EnvioResponse enviar(@Valid @RequestBody EnvioRequest req, HttpServletRequest http) {
        return service.enviar(req, http.getRemoteAddr());
    }
}
