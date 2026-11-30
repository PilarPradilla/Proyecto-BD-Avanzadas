package com.app.sabrosometro.model;

/** Alta de usuario hecha por el administrador (puede crear dueños y administradores). */
public record UsuarioNuevoRequest(String nombre, String correo, String contrasena,
                                  String rol, String estado) { }