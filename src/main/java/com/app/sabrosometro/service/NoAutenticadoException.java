package com.app.sabrosometro.service;

/** No hay sesión iniciada o las credenciales son incorrectas → HTTP 401. */
public class NoAutenticadoException extends RuntimeException {
    public NoAutenticadoException(String mensaje) { super(mensaje); }
}