package com.mulhermais.common;

import java.text.Normalizer;
import java.util.Locale;

/** Utilitários de texto compartilhados pela API. */
public final class Textos {

    private Textos() {
    }

    /** Ignora acentos, caixa e espaços extras ("São  Paulo" == "sao paulo"). */
    public static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Remove espaços nas pontas e devolve {@code null} para texto vazio. */
    public static String limparOuNulo(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }
}
