package com.app.sabrosometro.model;

import java.math.BigDecimal;

/** Un plato del menú inicial de RF-10. */
public record PlatoInicial(String nombre, String descripcion, BigDecimal precio) { }
