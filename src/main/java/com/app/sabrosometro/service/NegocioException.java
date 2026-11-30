package com.app.sabrosometro.service;

/** Regla de negocio o dato inválido → HTTP 400. */
public class NegocioException extends RuntimeException {
    public NegocioException(String mensaje) { super(mensaje); }
}