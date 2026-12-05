package com.mulhermais.contato;

import java.util.Optional;

/** Modelo de IA que gera texto. Vazio quando não está configurado, recusa ou falha. */
public interface GeradorTextoIa {

    Optional<String> gerar(String instrucoes, String entrada);
}
