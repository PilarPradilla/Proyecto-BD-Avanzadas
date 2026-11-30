package com.app.sabrosometro.model;

/**
 * POST/PUT de favoritos. El usuario sale de la sesión, no del JSON. tipoLista: "favorito" o "por_visitar".
 * idRestaurante es Integer porque el PUT solo manda tipoLista (el restaurante va en la URL) y Jackson 3
 * rechazaría con 400 un int ausente.
 */
public record FavoritoRequest(Integer idRestaurante, String tipoLista) { }