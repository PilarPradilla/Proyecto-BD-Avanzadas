package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.ComentarioModeracion;
import com.app.sabrosometro.model.VisibleRequest;
import com.app.sabrosometro.service.ModeracionService;

/**
 * Moderación de comentarios (solo administrador; lo exige SeguridadInterceptor).
 *   GET   /admin/comentarios?visible=true|false&restaurante=3   → lista para moderar   200
 *   PATCH /resenas/comentario/{id}/visible + {"visible":false}  → oculta o muestra      204 · 400 · 404
 */
@RestController
public class ModeracionController {

    private final ModeracionService service;

    public ModeracionController(ModeracionService service) {
        this.service = service;
    }

    @GetMapping("/admin/comentarios")
    public List<ComentarioModeracion> listar(
            @RequestParam(name = "visible", required = false) Boolean visible,
            @RequestParam(name = "restaurante", required = false) Integer restaurante) {
        return service.listar(visible, restaurante);
    }

    @PatchMapping("/resenas/comentario/{id}/visible")
    public ResponseEntity<Void> cambiarVisible(@PathVariable("id") int id,
                                               @RequestBody VisibleRequest req) {
        return service.cambiarVisible(id, req.visible())
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
