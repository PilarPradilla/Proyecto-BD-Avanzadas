package com.app.sabrosometro.model;

/** Cuerpo de POST /auth/registro (RF-01). El rol NO viene aquí: siempre es cliente. */
public record RegistroRequest(String nombre, String correo, String contrasena) { }