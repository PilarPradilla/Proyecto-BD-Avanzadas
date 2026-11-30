package com.app.sabrosometro.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Filtros ya validados y normalizados. Cualquier campo null/vacío significa "sin filtro".
 *   texto        → RF-03: nombre, tipo de comida, zona u ocasión (coincidencia parcial)
 *   tipos/zonas  → chips: el restaurante debe estar en alguno de los elegidos
 *   ocasiones    → RF-03/OE-3: ids de ocasión con al menos un voto en el restaurante
 *   criterio     → RF-04: general | sabor | atencion | ambiente | limpieza
 *   minCalif     → RF-04: promedio mínimo (0..5) de ese criterio
 *   precioMin/Max→ RF-05: rango del precio promedio por plato
 *   orden        → nombre | calificacion | precio_asc | precio_desc
 */
public record FiltroRestaurantes(String texto, List<String> tipos, List<String> zonas,
                                 List<Integer> ocasiones, String criterio, BigDecimal minCalif,
                                 BigDecimal precioMin, BigDecimal precioMax, String orden) { }