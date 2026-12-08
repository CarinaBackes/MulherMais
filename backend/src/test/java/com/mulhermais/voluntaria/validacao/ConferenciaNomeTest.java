package com.mulhermais.voluntaria.validacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConferenciaNomeTest {

    @Test
    void confereIgnorandoAcentosCaixaParticulasETitulos() {
        assertThat(ConferenciaNome.confere("Ana Souza", "ANA CLARA DE SOUZA")).isTrue();
        assertThat(ConferenciaNome.confere("Dra. Lúcia  Teixeira", "Lucia Teixeira")).isTrue();
        assertThat(ConferenciaNome.confere("Ana Clara de Souza", "Ana Clara Souza")).isTrue();
    }

    @Test
    void naoConfereNomesDiferentes() {
        assertThat(ConferenciaNome.confere("Ana Souza", "Ana Clara Lima")).isFalse();
        assertThat(ConferenciaNome.confere("Clara Souza", "Ana Clara de Souza")).isFalse();
        assertThat(ConferenciaNome.confere("Ana", "Ana Souza")).isFalse();
        assertThat(ConferenciaNome.confere("Ana Souza", null)).isFalse();
    }

    @Test
    void mesmoNomeExigeNomeCompletoIgual() {
        org.assertj.core.api.Assertions.assertThat(ConferenciaNome.mesmoNome("Ana Clara de Souza", "ANA CLARA SOUZA")).isTrue();
        org.assertj.core.api.Assertions.assertThat(ConferenciaNome.mesmoNome("Ana Souza", "Ana Clara de Souza")).isFalse();
        org.assertj.core.api.Assertions.assertThat(ConferenciaNome.mesmoNome("Ana Souza Pereira", "Ana Souza")).isFalse();
    }
}
