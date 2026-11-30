package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.Plato;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.PlatoRepository;
import com.app.sabrosometro.service.PlatoService;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Endpoints REST de "platos". Las escrituras las hace el administrador o el dueño del
 * restaurante (el interceptor filtra por rol; PlatoService verifica que sea SU restaurante).
 *   GET    /platos                          → lista todos              200
 *   GET    /platos/{id}                     → uno por id               200 · 404
 *   GET    /platos/restaurante/{id}         → los de un restaurante    200
 *   POST   /platos          + JSON          → crea                     201 · 400 · 403 · 409
 *   PUT    /platos/{id}     + JSON          → cambia precio/descripción 200 · 400 · 403 · 404
 *   DELETE /platos/{id}                     → elimina                  204 · 403 · 404
 */
@RestController
@RequestMapping("/platos")
public class PlatoController {

    private final PlatoRepository repo;
    private final PlatoService service;
    private final SesionService sesion;

    public PlatoController(PlatoRepository repo, PlatoService service, SesionService sesion) {
        this.repo = repo;
        this.service = service;
        this.sesion = sesion;
    }

    @GetMapping
    public List<Plato> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Plato> buscar(@PathVariable("id") int id) {
        return repo.findById(id)
                   .map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/restaurante/{idRestaurante}")
    public List<Plato> porRestaurante(@PathVariable("idRestaurante") int idRestaurante) {
        return repo.findByRestaurante(idRestaurante);
    }

    @PostMapping
    public ResponseEntity<Plato> crear(@RequestBody Plato plato, HttpSession session) {
        Usuario actor = sesion.requerir(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(plato, actor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Plato> actualizar(@PathVariable("id") int id,
                                            @RequestBody Plato plato, HttpSession session) {
        Usuario actor = sesion.requerir(session);
        return service.actualizar(id, plato, actor)
                      .map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") int id, HttpSession session) {
        Usuario actor = sesion.requerir(session);
        return service.eliminar(id, actor)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
} 