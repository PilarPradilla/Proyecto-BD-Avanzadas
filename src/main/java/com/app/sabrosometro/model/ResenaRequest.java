package com.app.sabrosometro.model;

/**
 * El JSON que llega a POST /resenas (RF-07) y PUT /resenas (RF-18):
 * { "idRestaurante": 3, "sabor": 4, "atencionCliente": 5, "ambiente": 3, "limpieza": 4,
 *   "comentario": "Muy buena atención" }      <- comentario es opcional
 *
 * Todos los campos son Integer (no int) A PROPÓSITO: Spring Boot 4 usa Jackson 3, que rechaza con 400
 * ("Cannot map null into type int") cualquier campo int que falte en el JSON. Con Integer el campo
 * ausente llega como null y ResenaService responde un 400 con un mensaje claro.
 *
 * "idUsuario" NO lo manda el cliente: el controller lo reemplaza SIEMPRE por el usuario de la sesión.
 * En PUT el campo "comentario" se ignora (RF-18 solo modifica los 4 criterios).
 */
public record ResenaRequest(Integer idUsuario, Integer idRestaurante,
                            Integer sabor, Integer atencionCliente, Integer ambiente, Integer limpieza,
                            String comentario) { }