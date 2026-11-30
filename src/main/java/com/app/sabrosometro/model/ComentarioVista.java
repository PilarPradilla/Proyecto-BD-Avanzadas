package com.app.sabrosometro.model;

import java.time.LocalDateTime;

/** Un comentario visible de un restaurante, con el nombre de quien lo escribió (para pintarlo en la página). */
public record ComentarioVista(int idComentario, int idUsuario, String nombreUsuario,
                              String texto, LocalDateTime fecha) { }
