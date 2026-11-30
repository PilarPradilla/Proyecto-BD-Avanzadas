package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** Resumen de un restaurante para el panel del dueño. precioPromedioPlato es null si no tiene platos. */
public record RestauranteDueno(int idRestaurante, String nombre, String tipoComida, String zona,
                               BigDecimal promedioGeneral, int totalCalificaciones,
                               int totalPlatos, BigDecimal precioPromedioPlato) { }
