package com.app.sabrosometro.model;

/** P5: cuántos usuarios tienen un restaurante en sus listas (y cuántos en cada una). */
public record FavoritosPorRestaurante(int idRestaurante, String restaurante, int usuarios, int enFavoritos, int porVisitar) { }
