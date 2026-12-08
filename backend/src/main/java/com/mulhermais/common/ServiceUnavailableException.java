package com.mulhermais.common;

/** Funcionalidade sem configuração no servidor ou serviço externo fora do ar. HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
