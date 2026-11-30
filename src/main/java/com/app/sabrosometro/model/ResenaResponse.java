package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** Lo que devuelve una reseña exitosa: el promedio del restaurante ya recalculado por el trigger RN-13. */
public record ResenaResponse(String mensaje, int idRestaurante,
                             BigDecimal promedioGeneral, int totalCalificaciones) { }
