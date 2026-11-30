package com.app.sabrosometro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Un cambio de precio (RN-15 / RNF-06) con nombres legibles: plato y usuario que lo hizo. */
public record HistorialPrecioVista(int idHistorial, int idPlato, String nombrePlato, String nombreUsuario,
                                   BigDecimal precioAnterior, BigDecimal precioNuevo, LocalDateTime fecha) { }
