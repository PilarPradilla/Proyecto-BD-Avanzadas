package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.ComparacionRestaurante;
import com.app.sabrosometro.service.ComparacionService;

/**
 * Comparación de restaurantes (módulo de clientes). Cualquier usuario con sesión.
 *   GET /api/comparar?ids=1,2,3     (también vale ids=1&ids=2&ids=3)
 *   → 200 con los restaurantes en el orden pedido · 400 si hay menos de 2, más de 4 o alguno no existe
 * La ruta empieza por /api para que SeguridadConfig ya exija sesión (no hay que tocar esa clase).
 */
@RestController
@RequestMapping("/api/comparar")
public class ComparacionController {

    private final ComparacionService service;

    public ComparacionController(ComparacionService service) {
        this.service = service;
    }

    @GetMapping
    public List<ComparacionRestaurante> comparar(@RequestParam(name = "ids") List<Integer> ids) {
        return service.comparar(ids);
    }
}
