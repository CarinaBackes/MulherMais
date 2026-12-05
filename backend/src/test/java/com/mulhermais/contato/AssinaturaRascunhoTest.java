package com.mulhermais.contato;

import com.mulhermais.config.MulherMaisProperties;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AssinaturaRascunhoTest {

    private final AssinaturaRascunho assinatura = new AssinaturaRascunho(new MulherMaisProperties());

    @Test
    void confereSomenteOsMesmosCamposDentroDoPrazo() {
        Instant agora = Instant.now();
        String token = assinatura.assinar(agora.plusSeconds(60), "s1", "7", "texto");

        assertThat(assinatura.confere(token, agora, "s1", "7", "texto")).isTrue();
        assertThat(assinatura.confere(token, agora, "s1", "7", "texto alterado")).isFalse();
        assertThat(assinatura.confere(token, agora, "s1", "8", "texto")).isFalse();
        assertThat(assinatura.confere(token, agora.plusSeconds(120), "s1", "7", "texto")).isFalse();
        assertThat(assinatura.confere("999999999999." + token.split("\\.")[1], agora, "s1", "7", "texto")).isFalse();
        assertThat(assinatura.confere("lixo", agora, "s1")).isFalse();
        assertThat(assinatura.confere(null, agora, "s1")).isFalse();
    }

    @Test
    void separadorEntreCamposEvitaColisao() {
        Instant exp = Instant.now().plusSeconds(60);
        assertThat(assinatura.assinar(exp, "ab", "c")).isNotEqualTo(assinatura.assinar(exp, "a", "bc"));
    }
}
