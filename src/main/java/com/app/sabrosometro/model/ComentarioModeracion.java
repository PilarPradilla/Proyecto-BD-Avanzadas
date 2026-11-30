package com.app.sabrosometro.model;

import java.time.LocalDateTime;

/** Un comentario tal como lo ve el administrador al moderar: incluye ocultos, autor y restaurante. */
public record ComentarioModeracion(int idComentario, int idUsuario, String nombreUsuario,
                                   String estadoUsuario, int idRestaurante, String nombreRestaurante,
                                   String texto, LocalDateTime fecha, boolean visible) { }
