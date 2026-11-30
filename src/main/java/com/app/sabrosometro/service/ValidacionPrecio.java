package com.app.sabrosometro.service;

import java.math.BigDecimal;

/**
 * RN-07 (precio > 0) más los límites de la columna NUMERIC(10,2): como máximo 2 decimales y
 * 99.999.999,99. Sin esto, un precio como 10.555 se guardaba redondeado en silencio y uno de 1e12
 * terminaba en un 409 en inglés ("numeric field overflow").
 */
final class ValidacionPrecio {

    private static final BigDecimal MAXIMO = new BigDecimal("99999999.99");

    private ValidacionPrecio() { }

    static void validar(BigDecimal precio, String etiqueta) {
        if (precio == null || precio.signum() <= 0) {
            throw new NegocioException(etiqueta + " debe tener un precio mayor que cero");
        }
        if (precio.stripTrailingZeros().scale() > 2) {
            throw new NegocioException(etiqueta + ": el precio admite como máximo 2 decimales");
        }
        if (precio.compareTo(MAXIMO) > 0) {
            throw new NegocioException(etiqueta + ": el precio no puede superar 99.999.999,99");
        }
    }
}
