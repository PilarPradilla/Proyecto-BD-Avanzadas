package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** P9: un plato que cuesta más que el promedio de los platos de su propio restaurante. */
public record PlatoSobrePromedio(int idPlato, String plato, String restaurante, BigDecimal precio, BigDecimal precioPromedioRestaurante) { }
