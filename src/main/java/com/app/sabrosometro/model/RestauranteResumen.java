package com.app.sabrosometro.model;

import java.math.BigDecimal;

/**
 * Una fila de la búsqueda (RF-03 a RF-05): datos del restaurante más sus promedios calculados.
 * Incluye los mismos nombres que Restaurante (idRestaurante, nombre, ...) para que las
 * tarjetas del front sigan funcionando igual.
 * Los promedios por criterio y el precio son null si todavía no hay calificaciones o platos.
 */
public record RestauranteResumen(int idRestaurante, String nombre, String tipoComida,
                                 String direccion, String zona,
                                 BigDecimal promedioGeneral, int totalCalificaciones,
                                 BigDecimal precioPromedioPlato,
                                 BigDecimal promedioSabor, BigDecimal promedioAtencion,
                                 BigDecimal promedioAmbiente, BigDecimal promedioLimpieza) { }