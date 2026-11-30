package com.app.sabrosometro.model;

/** Cuerpo de PATCH /resenas/comentario/{id}/visible → {"visible": true|false}. */
public record VisibleRequest(Boolean visible) { }
