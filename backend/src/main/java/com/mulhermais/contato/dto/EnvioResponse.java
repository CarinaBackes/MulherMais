package com.mulhermais.contato.dto;

import com.mulhermais.contato.StatusEnvio;

public record EnvioResponse(StatusEnvio status, String mensagem) {
}
