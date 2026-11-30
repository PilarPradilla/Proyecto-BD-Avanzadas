package com.app.sabrosometro.model;

/**
 * El JSON que llega a POST /resenas (RF-07) y PUT /resenas (RF-18):
 * { "idUsuario": 12, "idRestaurante": 3,
 *   "sabor": 4, "atencionCliente": 5, "ambiente": 3, "limpieza": 4,
 *   "comentario": "Muy buena atención" }      <- comentario es opcional
 *
 * Tipos primitivos (int) a propósito: si falta un campo en el JSON vale 0,
 * y el servicio lo rechaza con un mensaje claro en vez de fallar con un NULL.
 * En PUT el campo "comentario" se ignora (RF-18 solo modifica los 4 criterios).
 */
public record ResenaRequest(int idUsuario, int idRestaurante,
                            int sabor, int atencionCliente, int ambiente, int limpieza,
                            String comentario) { }
