package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** El plato con mejor promedio de un restaurante (solo entre los que tienen calificaciones). */
public record PlatoDestacado(String nombre, BigDecimal promedio, int totalCalificaciones) { }
