package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** P10: un usuario con más comentarios que el promedio por usuario de la plataforma. */
public record UsuarioActivo(int idUsuario, String nombre, int comentarios, BigDecimal promedioPlataforma) { }
