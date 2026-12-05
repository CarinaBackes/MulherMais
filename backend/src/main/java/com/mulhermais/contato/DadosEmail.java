package com.mulhermais.contato;

import com.mulhermais.voluntaria.Area;

/**
 * Tudo o que pode entrar no e-mail para a voluntária. Nada além disso é enviado à IA
 * nem à voluntária.
 *
 * @param resumo resumo opcional escrito pela usuária (pode ser null)
 */
public record DadosEmail(String nomeVoluntaria, Area area, String contato, String resumo) {
}
