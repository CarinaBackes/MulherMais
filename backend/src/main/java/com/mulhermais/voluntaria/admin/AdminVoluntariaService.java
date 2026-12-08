package com.mulhermais.voluntaria.admin;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ResourceNotFoundException;
import com.mulhermais.common.Textos;
import com.mulhermais.voluntaria.*;
import com.mulhermais.voluntaria.validacao.ConferenciaNome;
import com.mulhermais.voluntaria.validacao.ConsultaRegistroService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class AdminVoluntariaService {

    private final VoluntariaRepository voluntarias;
    private final VoluntariaVinculos vinculos;
    private final ConsultaRegistroService consulta;

    public AdminVoluntariaService(VoluntariaRepository voluntarias, VoluntariaVinculos vinculos,
                                  ConsultaRegistroService consulta) {
        this.voluntarias = voluntarias;
        this.vinculos = vinculos;
        this.consulta = consulta;
    }

    @Transactional(readOnly = true)
    public List<VoluntariaAdminDTO> listar(StatusAprovacao status) {
        List<Voluntaria> lista = status == null
                ? voluntarias.findAllByOrderByDataCadastroAsc()
                : voluntarias.findByStatusAprovacaoOrderByDataCadastroAsc(status);
        return lista.stream().map(this::toDto).toList();
    }

    public VoluntariaAdminDTO validarRegistro(int id, AdminRequests.ValidacaoManual req) {
        if (req.status() == StatusValidacao.PENDENTE) {
            throw new InvalidInputException("Na conferência manual, use VALIDADO ou INVALIDO.");
        }
        Voluntaria v = buscar(id);
        String obs = Textos.limparOuNulo(req.observacao());
        for (RegistroProfissional r : v.getRegistros()) {
            r.setStatusValidacao(req.status());
            r.setResultado("Conferido manualmente pela equipe" + (obs == null ? "." : ": " + obs));
            r.setDataConsulta(LocalDateTime.now());
        }
        return toDto(v);
    }

    /** Roda de novo a consulta automática (ex.: depois de configurar a API de um conselho). */
    public VoluntariaAdminDTO reconsultar(int id) {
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
        return toDto(v);
    }

    public VoluntariaAdminDTO decidir(int id, AdminRequests.Decisao req) {
        if (req.status() == StatusAprovacao.AGUARDANDO) {
            throw new InvalidInputException("A decisão deve ser APROVADO ou REPROVADO.");
        }
        Voluntaria v = buscar(id);
        if (req.status() == StatusAprovacao.APROVADO) {
            List<String> pendencias = pendencias(v);
            if (!pendencias.isEmpty()) {
                throw new InvalidInputException("Ainda não dá para aprovar: " + String.join(" ", pendencias));
            }
        }
        v.setStatusAprovacao(req.status());
        v.setDataAprovacao(LocalDateTime.now());
        v.setObservacaoEquipe(Textos.limparOuNulo(req.observacao()));
        return toDto(v);
    }

    /** O que falta para aprovar: e-mail, identidade (gov.br), registro validado e nomes iguais. */
    static List<String> pendencias(Voluntaria v) {
        List<String> p = new ArrayList<>();
        if (!v.isEmailConfirmado()) {
            p.add("A voluntária ainda não confirmou o e-mail.");
        }
        if (!v.isIdentidadeConfirmada()) {
            p.add("A identidade ainda não foi confirmada (termo não assinado pelo gov.br).");
        }
        if (v.getRegistros().stream().noneMatch(r -> r.getStatusValidacao() == StatusValidacao.VALIDADO)) {
            p.add("O registro profissional ainda não foi validado.");
        }
        for (RegistroProfissional r : v.getRegistros()) {
            if (Boolean.FALSE.equals(nomeConfere(v, r))) {
                p.add("O nome no conselho (" + r.getNomeConsulta() + ") é diferente do nome do certificado gov.br ("
                        + v.getNomeAssinante() + ").");
            }
        }
        return p;
    }

    private static Boolean nomeConfere(Voluntaria v, RegistroProfissional r) {
        if (v.getNomeAssinante() == null || r.getNomeConsulta() == null) {
            return null;
        }
        return ConferenciaNome.mesmoNome(r.getNomeConsulta(), v.getNomeAssinante());
    }

    private Voluntaria buscar(int id) {
        return voluntarias.findComRegistrosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voluntária não encontrada: " + id));
    }

    private VoluntariaAdminDTO toDto(Voluntaria v) {
        var atuacao = vinculos.atuacao(v.getId());
        var regs = v.getRegistros().stream().map(r -> new VoluntariaAdminDTO.Registro(
                r.getId(), r.getConselho(), r.getNumero(), r.getEstado().getUf(), r.getStatusValidacao(),
                r.getNomeConsulta(), r.getSituacaoConsulta(), r.getResultado(), r.getDataConsulta(),
                r.getConselho().getNomeConsulta(), r.getConselho().getUrlConsulta(), nomeConfere(v, r))).toList();
        List<String> pendencias = pendencias(v);
        return new VoluntariaAdminDTO(v.getId(), v.getNome(), v.getEmail(), v.getTelefone(), v.getDescricao(),
                v.getDataCadastro(), v.getStatusAprovacao(), v.getObservacaoEquipe(), v.isVisivelNoChatbot(),
                atuacao.areas(), atuacao.online(), atuacao.cidades(), regs, v.isEmailConfirmado(),
                v.getDataEmailConfirmado(), v.isIdentidadeConfirmada(), v.getDataIdentidadeConfirmada(),
                v.getNomeAssinante(), v.getEmissorAssinatura(), v.getResultadoAssinatura(), pendencias.isEmpty(),
                pendencias);
    }
}
