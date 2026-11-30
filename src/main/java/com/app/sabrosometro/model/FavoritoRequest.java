package com.app.sabrosometro.model;

/** POST/PUT de favoritos. El usuario sale de la sesión, no del JSON. tipoLista: "favorito" o "por_visitar" (opcional en POST). */
public record FavoritoRequest(int idRestaurante, String tipoLista) { }
