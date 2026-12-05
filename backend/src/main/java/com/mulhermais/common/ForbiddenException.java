package com.mulhermais.common;

/** Acesso negado (ex.: token da equipe ausente ou inválido). HTTP 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
