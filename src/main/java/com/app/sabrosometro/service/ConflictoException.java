package com.app.sabrosometro.service;

/** El recurso ya existe o choca con otro (correo repetido, etc.) → HTTP 409. */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) { super(mensaje); }
}