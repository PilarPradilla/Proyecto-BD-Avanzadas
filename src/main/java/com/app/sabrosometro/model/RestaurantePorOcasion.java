package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** Una fila del ranking "mejores restaurantes para una ocasión". */
public record RestaurantePorOcasion(int idRestaurante, String nombre, String tipoComida,
                                    String zona, BigDecimal promedioGeneral, int votos) { }
