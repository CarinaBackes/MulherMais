package com.mulhermais.voluntaria;

import com.mulhermais.common.ApiError;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaRequest;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Voluntárias", description = "Cadastro \"Seja voluntária\"")
@RestController
@RequestMapping("/api/v1/voluntarias")
public class VoluntariaController {

    private final CadastroVoluntariaService cadastro;

    public VoluntariaController(CadastroVoluntariaService cadastro) {
        this.cadastro = cadastro;
    }

    @Operation(summary = "Cadastra uma voluntária e confere o registro profissional",
            description = "Registro ativo e nome conferindo na consulta oficial: statusValidacao = VALIDADO. "
                    + "Caso contrário, PENDENTE para conferência manual da equipe. "
                    + "Em ambos os casos o cadastro fica AGUARDANDO aprovação da equipe.")
    @ApiResponse(responseCode = "201", description = "Cadastro recebido")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "E-mail ou registro já cadastrado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroVoluntariaResponse cadastrar(@Valid @RequestBody CadastroVoluntariaRequest req) {
        return cadastro.cadastrar(req);
    }
}
