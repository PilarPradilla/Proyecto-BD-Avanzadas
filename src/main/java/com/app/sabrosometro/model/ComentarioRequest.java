package com.app.sabrosometro.model;

/** POST /resenas/comentario: un comentario suelto. El autor es el usuario de la sesión. */
public record ComentarioRequest(int idRestaurante, String texto) { }
