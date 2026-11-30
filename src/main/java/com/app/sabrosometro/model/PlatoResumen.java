package com.app.sabrosometro.model;

/**
 * Cómo va un plato: promedio y número de calificaciones de todos, y la nota que puso el usuario
 * de la sesión (null si todavía no lo ha calificado).
 */
public record PlatoResumen(int idPlato, double promedio, int total, Integer miPuntuacion) { }
