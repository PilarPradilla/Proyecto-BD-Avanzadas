package com.app.sabrosometro.service;

/** Hay sesión pero el rol no permite la operación (RNF-02) → HTTP 403. */
public class PermisoException extends RuntimeException {
    public PermisoException(String mensaje) { super(mensaje); }
}