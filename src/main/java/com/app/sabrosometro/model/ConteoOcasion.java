package com.app.sabrosometro.model;

/** Cuántos votos tiene una ocasión en un restaurante (incluye las de 0 votos). */
public record ConteoOcasion(int idOcasion, String nombre, int votos) { }
