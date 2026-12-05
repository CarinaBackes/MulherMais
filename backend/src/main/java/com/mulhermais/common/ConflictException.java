package com.mulhermais.common;

/** O recurso já existe (ex.: e-mail ou registro profissional já cadastrado). HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
