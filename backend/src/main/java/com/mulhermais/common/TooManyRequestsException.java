package com.mulhermais.common;

/** Limite de uso atingido. HTTP 429. */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
