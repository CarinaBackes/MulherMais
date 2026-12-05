package com.mulhermais.contato;

import com.mulhermais.voluntaria.Area;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RedatorEmailTest {

    private static final DadosEmail DADOS =
            new DadosEmail("Dra. Ana", Area.PSICOLOGICA, "maria@seguro.example", "Quero conversar à noite.");

    @Test
    void usaTextoDaIaQuandoTrazOContato() {
        AtomicReference<String> entrada = new AtomicReference<>();
        var redator = new RedatorEmail((instrucoes, e) -> {
            entrada.set(e);
            return Optional.of("Olá, Dra. Ana! Uma usuária pediu contato: maria@seguro.example. Equipe Mulher+");
        });
        var r = redator.redigir(DADOS);
        assertThat(r.redigidoPorIa()).isTrue();
        assertThat(r.corpo()).startsWith("Olá, Dra. Ana!").contains("não guarda o conteúdo");
        assertThat(entrada.get()).contains("<resumo>Quero conversar à noite.</resumo>").contains("maria@seguro.example");
    }

    @Test
    void voltaAoTextoPadraoQuandoAIaFalhaOuAlteraOContato() {
        var semIa = new RedatorEmail((i, e) -> Optional.empty()).redigir(DADOS);
        assertThat(semIa.redigidoPorIa()).isFalse();
        assertThat(semIa.corpo()).contains("maria@seguro.example").contains("Quero conversar à noite.");

        var contatoAlterado = new RedatorEmail((i, e) -> Optional.of("Fale com maria@outro.example")).redigir(DADOS);
        assertThat(contatoAlterado.redigidoPorIa()).isFalse();

        var comLacuna = new RedatorEmail((i, e) -> Optional.of("Olá [nome], contato maria@seguro.example")).redigir(DADOS);
        assertThat(comLacuna.redigidoPorIa()).isFalse();
    }

    @Test
    void assuntoIndicaArea() {
        assertThat(ModeloEmail.assunto(DADOS)).isEqualTo("Mulher+: pedido de contato (ajuda psicológica)");
    }
}
