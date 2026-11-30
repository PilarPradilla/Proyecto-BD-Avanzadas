package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** P8: un plato del ranking de los más caros del catálogo. */
public record PlatoCaro(int idPlato, String plato, String restaurante, BigDecimal precio) { }
