package com.app.sabrosometro.model;

/** Cuerpo de POST /auth/login. */
public record LoginRequest(String correo, String contrasena) { }