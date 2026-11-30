package com.app.sabrosometro.model;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/**
 * Todo lo que la pantalla de comparación muestra de un restaurante, con los mismos criterios
 * para todos (Entrega 1, "comparar restaurantes con los mismos criterios").
 * Los promedios y precios son null si todavía no hay calificaciones o platos.
 */
public record ComparacionRestaurante(int idRestaurante, String nombre, String tipoComida, String zona,
                                     String direccion, LocalTime horaApertura, LocalTime horaCierre,
                                     BigDecimal promedioGeneral, int totalCalificaciones,
                                     BigDecimal promedioSabor, BigDecimal promedioAtencion,
                                     BigDecimal promedioAmbiente, BigDecimal promedioLimpieza,
                                     BigDecimal precioPromedioPlato, BigDecimal precioMinimo,
                                     BigDecimal precioMaximo, int totalPlatos,
                                     List<ConteoOcasion> topOcasiones, PlatoDestacado platoMejorCalificado) { }
