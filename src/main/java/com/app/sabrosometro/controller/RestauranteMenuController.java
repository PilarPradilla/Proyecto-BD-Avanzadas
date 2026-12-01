package com.app.sabrosometro.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.app.sabrosometro.model.RestauranteConMenuRequest;
import com.app.sabrosometro.service.RestauranteMenuService;

/**
 * RF-10 (solo administrador; lo exige el interceptor).
 *   POST /restaurantes-con-menu  (multipart/form-data) → 201 · 400 (validación o regla del procedimiento) · 403
 *     - parte "datos":  JSON con RestauranteConMenuRequest
 *     - parte "imagen": archivo JPG/PNG, OPCIONAL (máx. 5 MB)
 * Todo o nada: si cualquier plato o la imagen son inválidos no se crea el restaurante.
 */
@RestController
@RequestMapping("/restaurantes-con-menu")
public class RestauranteMenuController {

    private final RestauranteMenuService service;

    public RestauranteMenuController(RestauranteMenuService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> crear(
            @RequestPart("datos") RestauranteConMenuRequest r,
            @RequestPart(value = "imagen", required = false) MultipartFile imagen) {
        service.registrar(r, imagen);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("mensaje", "Restaurante registrado con su menú"));
    }
}
