package com.mulhermais.voluntaria;

import com.mulhermais.common.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConselhoTest {

    @Test
    void normalizaNumeros() {
        assertThat(Conselho.CRP.normalizarNumero(" 06/123.456 ")).isEqualTo("06/123456");
        assertThat(Conselho.CRP.normalizarNumero("0612345")).isEqualTo("06/12345");
        assertThat(Conselho.OAB.normalizarNumero("123.456")).isEqualTo("123456");
        assertThat(Conselho.OAB.normalizarNumero("12345a")).isEqualTo("12345A");
        assertThat(Conselho.CRM.normalizarNumero("98-765")).isEqualTo("98765");
    }

    @Test
    void recusaFormatosInvalidos() {
        assertThatThrownBy(() -> Conselho.CRP.normalizarNumero("6/1")).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> Conselho.CRM.normalizarNumero("12A")).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> Conselho.OAB.normalizarNumero("")).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void areaDefineConselho() {
        assertThat(Area.PSICOLOGICA.getConselho()).isEqualTo(Conselho.CRP);
        assertThat(Area.JURIDICA.getConselho()).isEqualTo(Conselho.OAB);
        assertThat(Area.MEDICA.getConselho()).isEqualTo(Conselho.CRM);
    }
}
