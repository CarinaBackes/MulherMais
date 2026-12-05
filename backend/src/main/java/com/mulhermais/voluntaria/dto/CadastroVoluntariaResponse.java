package com.mulhermais.voluntaria.dto;

import com.mulhermais.voluntaria.StatusAprovacao;
import com.mulhermais.voluntaria.StatusValidacao;

public record CadastroVoluntariaResponse(
        Integer id,
        StatusValidacao statusValidacao,
        StatusAprovacao statusAprovacao,
        String mensagem) {
}
