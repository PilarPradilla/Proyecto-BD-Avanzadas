package com.app.sabrosometro.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.RestauranteConMenuRequest;
import com.app.sabrosometro.service.RestauranteMenuService;

/**
 * RF-10 (solo administrador; lo exige el interceptor).
 *   POST /restaurantes-con-menu + JSON → 201 · 400 (validación o regla del procedimiento) · 403
 * Todo o nada: si cualquier plato es inválido no se crea el restaurante.
 */
@RestController
@RequestMapping("/restaurantes-con-menu")
public class RestauranteMenuController {

    private final RestauranteMenuService service;

    public RestauranteMenuController(RestauranteMenuService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> crear(@RequestBody RestauranteConMenuRequest r) {
        service.registrar(r);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("mensaje", "Restaurante registrado con su menú"));
    }
}
