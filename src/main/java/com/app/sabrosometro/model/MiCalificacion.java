package com.app.sabrosometro.model;

import java.time.LocalDate;

/** La calificación que YO ya di a un restaurante: sirve para precargar el formulario en modo "modificar". */
public record MiCalificacion(int sabor, int atencionCliente, int ambiente, int limpieza, LocalDate fecha) { }
