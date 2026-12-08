package com.mulhermais.voluntaria.admin;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ResourceNotFoundException;
import com.mulhermais.common.Textos;
import com.mulhermais.voluntaria.*;
import com.mulhermais.voluntaria.validacao.ConsultaRegistroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminVoluntariaService {

    private final VoluntariaRepository voluntarias;
    private final VoluntariaVinculos vinculos;
    private final ConsultaRegistroService consulta;
    private final HistoricoEquipeRepository historico;

    public AdminVoluntariaService(VoluntariaRepository voluntarias, VoluntariaVinculos vinculos,
                                  ConsultaRegistroService consulta, HistoricoEquipeRepository historico) {
        this.voluntarias = voluntarias;
        this.vinculos = vinculos;
        this.consulta = consulta;
        this.historico = historico;
    }

    @Transactional(readOnly = true)
    public List<VoluntariaAdminDTO> listar(StatusAprovacao status) {
        List<Voluntaria> lista = status == null
                ? voluntarias.findAllByOrderByDataCadastroAsc()
                : voluntarias.findByStatusAprovacaoOrderByDataCadastroAsc(status);
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<HistoricoEquipe>> porVoluntaria = historico
                .findByVoluntariaIdInOrderByDataDescIdDesc(lista.stream().map(Voluntaria::getId).toList())
                .stream().collect(Collectors.groupingBy(HistoricoEquipe::getVoluntariaId));
        return lista.stream().map(v -> toDto(v, porVoluntaria.getOrDefault(v.getId(), List.of()))).toList();
    }

    public VoluntariaAdminDTO validarRegistro(int id, AdminRequests.ValidacaoManual req, String administrador) {
        if (req.status() == StatusValidacao.PENDENTE) {
            throw new InvalidInputException("Na conferência manual, use VALIDADO ou INVALIDO.");
        }
        Voluntaria v = buscar(id);
        String obs = Textos.limparOuNulo(req.observacao());
        for (RegistroProfissional r : v.getRegistros()) {
            r.setStatusValidacao(req.status());
            r.setResultado("Conferido manualmente por " + administrador + (obs == null ? "." : ": " + obs));
            r.setDataConsulta(LocalDateTime.now());
        }
        registrar(v, administrador, req.status() == StatusValidacao.VALIDADO
                ? HistoricoEquipe.Acao.REGISTRO_VALIDADO : HistoricoEquipe.Acao.REGISTRO_INVALIDO, obs);
        return toDto(v);
    }

    /** Roda de novo a consulta automática (ex.: depois de configurar a API de um conselho). */
    public VoluntariaAdminDTO reconsultar(int id, String administrador) {
        Voluntaria v = buscar(id);
        for (RegistroProfissional r : v.getRegistros()) {
            if (r.getStatusValidacao() == StatusValidacao.VALIDADO) {
                continue;
            }
            var c = consulta.conferir(r.getConselho(), r.getNumero(), r.getEstado().getUf(), v.getNome());
            r.setStatusValidacao(c.status());
            r.setNomeConsulta(c.nomeConsulta());
            r.setSituacaoConsulta(c.situacaoConsulta());
            r.setResultado(c.resultado());
            r.setDataConsulta(c.dataConsulta());
        }
        registrar(v, administrador, HistoricoEquipe.Acao.RECONSULTA, null);
        return toDto(v);
    }

    public VoluntariaAdminDTO decidir(int id, AdminRequests.Decisao req, String administrador) {
        if (req.status() == StatusAprovacao.AGUARDANDO) {
            throw new InvalidInputException("A decisão deve ser APROVADO ou REPROVADO.");
        }
        Voluntaria v = buscar(id);
        v.setStatusAprovacao(req.status());
        v.setDataAprovacao(LocalDateTime.now());
        v.setObservacaoEquipe(Textos.limparOuNulo(req.observacao()));
        registrar(v, administrador, req.status() == StatusAprovacao.APROVADO
                ? HistoricoEquipe.Acao.APROVADO : HistoricoEquipe.Acao.REPROVADO, v.getObservacaoEquipe());
        return toDto(v);
    }

    private void registrar(Voluntaria v, String administrador, HistoricoEquipe.Acao acao, String observacao) {
        historico.save(new HistoricoEquipe(v.getId(), administrador, acao, observacao));
    }

    private VoluntariaAdminDTO toDto(Voluntaria v) {
        historico.flush();
        return toDto(v, historico.findByVoluntariaIdInOrderByDataDescIdDesc(List.of(v.getId())));
    }

    private Voluntaria buscar(int id) {
        return voluntarias.findComRegistrosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voluntária não encontrada: " + id));
    }

    private VoluntariaAdminDTO toDto(Voluntaria v, List<HistoricoEquipe> acoes) {
        var atuacao = vinculos.atuacao(v.getId());
        var regs = v.getRegistros().stream().map(r -> new VoluntariaAdminDTO.Registro(
                r.getId(), r.getConselho(), r.getNumero(), r.getEstado().getUf(), r.getStatusValidacao(),
                r.getNomeConsulta(), r.getSituacaoConsulta(), r.getResultado(), r.getDataConsulta(),
                r.getConselho().getNomeConsulta(), r.getConselho().getUrlConsulta())).toList();
        return new VoluntariaAdminDTO(v.getId(), v.getNome(), v.getEmail(), v.getTelefone(), v.getDescricao(),
                v.getDataCadastro(), v.getStatusAprovacao(), v.getObservacaoEquipe(), v.isVisivelNoChatbot(),
                atuacao.areas(), atuacao.online(), atuacao.cidades(), regs,
                acoes.stream()
                        .filter(a -> a.getAcao() == HistoricoEquipe.Acao.APROVADO
                                || a.getAcao() == HistoricoEquipe.Acao.REPROVADO)
                        .map(HistoricoEquipe::getAdministrador).findFirst().orElse(null),
                acoes.stream().map(a -> new VoluntariaAdminDTO.Acao(a.getAdministrador(), a.getAcao(),
                        a.getObservacao(), a.getData())).toList());
    }
}
