package com.app.sabrosometro.model;

/** Edición de usuario por el administrador. No incluye contraseña. */
public record UsuarioEdicionRequest(String nombre, String correo, String rol, String estado) { }