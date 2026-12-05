package com.mulhermais.voluntaria.validacao;

import com.mulhermais.voluntaria.Conselho;
import com.mulhermais.voluntaria.StatusValidacao;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConsultaRegistroServiceTest {

    private static ConsultaRegistroService com(ResultadoConsulta r) {
        return new ConsultaRegistroService((conselho, numero, uf) -> r);
    }

    @Test
    void ativoENomeConferindoValida() {
        var c = com(ResultadoConsulta.encontrado("ANA CLARA DE SOUZA", "ATIVO", true))
                .conferir(Conselho.CRP, "06/1", "SP", "Ana Souza");
        assertThat(c.status()).isEqualTo(StatusValidacao.VALIDADO);
        assertThat(c.dataConsulta()).isNotNull();
    }

    @Test
    void demaisCasosFicamPendentes() {
        assertThat(com(ResultadoConsulta.indisponivel("sem config")).conferir(Conselho.CRM, "1", "RS", "Ana Souza")
                .status()).isEqualTo(StatusValidacao.PENDENTE);
        assertThat(com(ResultadoConsulta.naoEncontrado()).conferir(Conselho.CRM, "1", "RS", "Ana Souza")
                .status()).isEqualTo(StatusValidacao.PENDENTE);
        var inativo = com(ResultadoConsulta.encontrado("Ana Souza", "CANCELADO", false))
                .conferir(Conselho.OAB, "1", "RS", "Ana Souza");
        assertThat(inativo.status()).isEqualTo(StatusValidacao.PENDENTE);
        assertThat(inativo.resultado()).contains("CANCELADO");
        var outroNome = com(ResultadoConsulta.encontrado("Beatriz Lima", "ATIVO", true))
                .conferir(Conselho.OAB, "1", "RS", "Ana Souza");
        assertThat(outroNome.status()).isEqualTo(StatusValidacao.PENDENTE);
        assertThat(outroNome.resultado()).contains("nome");
    }
}
