package com.app.sabrosometro.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.RestauranteResumen;
import com.app.sabrosometro.service.BusquedaService;

/**
 * RF-03, RF-04, RF-05 — todos los parámetros son opcionales y se combinan con AND.
 * Los de lista se repiten: /restaurantes/buscar?tipo=Italiana&tipo=Árabe&zona=Chapinero
 *
 *   GET /restaurantes/buscar
 *       ?q=sushi                       texto: nombre, tipo, zona u ocasión
 *       &tipo=..&tipo=..               tipos de comida
 *       &zona=..&zona=..               zonas
 *       &ocasion=3&ocasion=5           ids de ocasión
 *       &criterio=sabor                general (por defecto) | sabor | atencion | ambiente | limpieza
 *       &minCalificacion=4             promedio mínimo del criterio (0..5)
 *       &precioMin=20000&precioMax=40000   rango del precio promedio por plato
 *       &orden=calificacion            nombre (por defecto) | calificacion | precio_asc | precio_desc
 *   → 200 con la lista · 400 con {"error": "..."} si algún valor es inválido
 *
 * "/restaurantes/buscar" es una ruta literal, así que tiene prioridad sobre "/restaurantes/{id}".
 */
@RestController
@RequestMapping("/restaurantes/buscar")
public class BusquedaController {

    private final BusquedaService service;

    public BusquedaController(BusquedaService service) {
        this.service = service;
    }

    @GetMapping
    public List<RestauranteResumen> buscar(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "tipo", required = false) List<String> tipo,
            @RequestParam(name = "zona", required = false) List<String> zona,
            @RequestParam(name = "ocasion", required = false) List<Integer> ocasion,
            @RequestParam(name = "criterio", required = false) String criterio,
            @RequestParam(name = "minCalificacion", required = false) BigDecimal minCalificacion,
            @RequestParam(name = "precioMin", required = false) BigDecimal precioMin,
            @RequestParam(name = "precioMax", required = false) BigDecimal precioMax,
            @RequestParam(name = "orden", required = false) String orden) {
        return service.buscar(q, tipo, zona, ocasion, criterio, minCalificacion,
                              precioMin, precioMax, orden);
    }
}