package com.mulhermais.voluntaria.admin;

import com.mulhermais.voluntaria.StatusAprovacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Painel da equipe: conferência manual do registro e aprovação dos cadastros. O token é conferido por {@link AdminAuth}. */
@Tag(name = "Equipe", description = "Aprovação de voluntárias (exige a chave da pessoa da equipe no cabeçalho X-Admin-Token)")
@RestController
@RequestMapping("/api/v1/admin/voluntarias")
public class AdminVoluntariaController {

    private final AdminVoluntariaService service;

    public AdminVoluntariaController(AdminVoluntariaService service) {
        this.service = service;
    }

    @Operation(summary = "Quem está usando o painel (confere a chave da pessoa da equipe)")
    @GetMapping("/sessao")
    public Sessao sessao(@RequestAttribute(AdminAuth.ADMINISTRADOR) String administrador) {
        return new Sessao(administrador);
    }

    /** Pessoa da equipe dona da chave enviada. */
    public record Sessao(String nome) {
    }

    @Operation(summary = "Lista os cadastros (filtro opcional por status de aprovação)")
    @GetMapping
    public List<VoluntariaAdminDTO> listar(@RequestParam(required = false) StatusAprovacao status) {
        return service.listar(status);
    }

    @Operation(summary = "Registra a conferência manual do registro profissional (VALIDADO ou INVALIDO)")
    @PostMapping("/{id}/validacao")
    public VoluntariaAdminDTO validar(@PathVariable int id, @Valid @RequestBody AdminRequests.ValidacaoManual req,
                                      @RequestAttribute(AdminAuth.ADMINISTRADOR) String administrador) {
        return service.validarRegistro(id, req, administrador);
    }

    @Operation(summary = "Roda de novo a consulta automática do registro")
    @PostMapping("/{id}/reconsulta")
    public VoluntariaAdminDTO reconsultar(@PathVariable int id,
                                          @RequestAttribute(AdminAuth.ADMINISTRADOR) String administrador) {
        return service.reconsultar(id, administrador);
    }

    @Operation(summary = "Aprova ou reprova o cadastro")
    @PostMapping("/{id}/aprovacao")
    public VoluntariaAdminDTO decidir(@PathVariable int id, @Valid @RequestBody AdminRequests.Decisao req,
                                      @RequestAttribute(AdminAuth.ADMINISTRADOR) String administrador) {
        return service.decidir(id, req, administrador);
    }
}
