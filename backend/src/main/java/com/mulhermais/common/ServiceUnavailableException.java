package com.mulhermais.common;

/** Funcionalidade sem configuração no servidor (ex.: SMTP). HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
