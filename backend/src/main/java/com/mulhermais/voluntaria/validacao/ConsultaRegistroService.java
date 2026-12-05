package com.mulhermais.voluntaria.validacao;

import com.mulhermais.voluntaria.Conselho;
import com.mulhermais.voluntaria.StatusValidacao;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Regra da fase 2: registro ativo e nome conferindo na consulta oficial = VALIDADO;
 * qualquer outro caso (consulta indisponível, registro não encontrado, inativo ou com outro
 * nome) = PENDENTE, para a equipe conferir manualmente.
 */
@Service
public class ConsultaRegistroService {

    public record Conferencia(StatusValidacao status, String nomeConsulta, String situacaoConsulta,
                              String resultado, LocalDateTime dataConsulta) {
    }

    private final ConsultaConselhoClient client;

    public ConsultaRegistroService(ConsultaConselhoClient client) {
        this.client = client;
    }

    public Conferencia conferir(Conselho conselho, String numero, String uf, String nomeInformado) {
        ResultadoConsulta r = client.consultar(conselho, numero, uf);
        LocalDateTime agora = LocalDateTime.now();

        if (!r.disponivel()) {
            return new Conferencia(StatusValidacao.PENDENTE, null, null, r.detalhe(), null);
        }
        if (!r.encontrado()) {
            return new Conferencia(StatusValidacao.PENDENTE, null, null, r.detalhe(), agora);
        }
        if (!r.ativo()) {
            return new Conferencia(StatusValidacao.PENDENTE, r.nome(), r.situacao(),
                    "Registro encontrado, mas a situação não é ativa: " + r.situacao() + ".", agora);
        }
        if (!ConferenciaNome.confere(nomeInformado, r.nome())) {
            return new Conferencia(StatusValidacao.PENDENTE, r.nome(), r.situacao(),
                    "Registro ativo, mas o nome no conselho não confere com o nome informado.", agora);
        }
        return new Conferencia(StatusValidacao.VALIDADO, r.nome(), r.situacao(),
                "Registro ativo e nome conferido na consulta oficial (" + conselho.getNomeConsulta() + ").", agora);
    }
}
