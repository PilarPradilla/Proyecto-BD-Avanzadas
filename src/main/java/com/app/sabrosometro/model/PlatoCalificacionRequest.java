package com.app.sabrosometro.model;

/** PUT /resenas/platos/{idPlato}: mi nota (1 a 5) para un plato; el comentario es opcional. */
public record PlatoCalificacionRequest(int puntuacion, String comentario) { }
