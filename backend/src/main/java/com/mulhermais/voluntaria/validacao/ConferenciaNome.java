package com.mulhermais.voluntaria.validacao;

import com.mulhermais.common.Textos;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Confere se o nome informado no cadastro é o mesmo que consta no conselho. */
public final class ConferenciaNome {

    /** Partículas e títulos ignorados na comparação. */
    private static final Set<String> IGNORADAS = Set.of("de", "da", "do", "das", "dos", "e", "d", "dr", "dra");

    private ConferenciaNome() {
    }

    /**
     * O nome confere quando o primeiro nome é igual e todos os nomes informados aparecem no
     * nome oficial (permite abreviar: "Ana Souza" confere com "Ana Clara de Souza").
     * Exige pelo menos nome e sobrenome.
     */
    public static boolean confere(String informado, String oficial) {
        List<String> a = partes(informado);
        List<String> b = partes(oficial);
        if (a.size() < 2 || b.isEmpty() || !a.get(0).equals(b.get(0))) {
            return false;
        }
        return b.containsAll(a);
    }

    /** Nomes completos iguais (sem diferenciar acentos, maiúsculas, partículas e títulos). */
    public static boolean mesmoNome(String a, String b) {
        List<String> pa = partes(a);
        return pa.size() >= 2 && pa.equals(partes(b));
    }

    private static List<String> partes(String nome) {
        String n = Textos.normalizar(nome).replaceAll("[^a-z\\s]", " ");
        return Arrays.stream(n.split("\\s+"))
                .filter(p -> !p.isBlank() && !IGNORADAS.contains(p))
                .toList();
    }
}
