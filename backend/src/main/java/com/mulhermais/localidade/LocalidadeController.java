package com.mulhermais.localidade;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Localidades", description = "Estados e cidades já cadastradas")
@RestController
@RequestMapping("/api/v1/localidades")
public class LocalidadeController {

    public record EstadoDTO(Integer id, String uf, String nome) {
    }

    private final LocalidadeService service;

    public LocalidadeController(LocalidadeService service) {
        this.service = service;
    }

    @Operation(summary = "Lista os 27 estados")
    @GetMapping("/estados")
    public List<EstadoDTO> estados() {
        return service.listarEstados().stream().map(e -> new EstadoDTO(e.getId(), e.getUf(), e.getNome())).toList();
    }

    @Operation(summary = "Lista as cidades já cadastradas em um estado")
    @GetMapping("/estados/{uf}/cidades")
    public List<String> cidades(@PathVariable String uf) {
        return service.listarCidades(service.estadoPorUf(uf)).stream().map(Cidade::getNome).toList();
    }
}
