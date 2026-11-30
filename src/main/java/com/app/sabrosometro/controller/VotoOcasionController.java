package com.app.sabrosometro.controller;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.ConteoOcasion;
import com.app.sabrosometro.model.RestaurantePorOcasion;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.model.VotoOcasion;
import com.app.sabrosometro.repository.VotoOcasionRepository;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Votos de ocasión (exigen sesión). El votante es SIEMPRE el usuario de la sesión.
 *   POST   /votos-ocasion + {"idRestaurante": 1, "idOcasion": 2}   → votar             201 · 400 · 409
 *   DELETE /votos-ocasion?idRestaurante=&idOcasion=               → quitar mi voto     204 · 404
 *   GET    /votos-ocasion/restaurante/{id}                        → votos por ocasión  200
 *   GET    /votos-ocasion/ocasion/{id}                            → ranking            200
 *   GET    /votos-ocasion/mios/restaurante/{id}                   → mis votos allí     200
 */
@RestController
@RequestMapping("/votos-ocasion")
public class VotoOcasionController {

    private final VotoOcasionRepository repo;
    private final SesionService sesion;

    public VotoOcasionController(VotoOcasionRepository repo, SesionService sesion) {
        this.repo = repo;
        this.sesion = sesion;
    }

    @PostMapping
    public ResponseEntity<?> votar(@RequestBody VotoOcasion voto, HttpSession session) {
        Usuario u = sesion.requerir(session);
        voto.setIdUsuario(u.getIdUsuario());      // se ignora el idUsuario del JSON
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(repo.insert(voto));
        } catch (DuplicateKeyException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ya votaste esa ocasión para este restaurante"));
        }
    }

    @DeleteMapping
    public ResponseEntity<Void> quitar(@RequestParam("idRestaurante") int idRestaurante,
                                       @RequestParam("idOcasion") int idOcasion,
                                       HttpSession session) {
        Usuario u = sesion.requerir(session);
        return repo.delete(u.getIdUsuario(), idRestaurante, idOcasion)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/restaurante/{idRestaurante}")
    public List<ConteoOcasion> conteo(@PathVariable("idRestaurante") int idRestaurante) {
        return repo.conteoPorRestaurante(idRestaurante);
    }

    @GetMapping("/ocasion/{idOcasion}")
    public List<RestaurantePorOcasion> ranking(@PathVariable("idOcasion") int idOcasion) {
        return repo.restaurantesPorOcasion(idOcasion);
    }

    @GetMapping("/mios/restaurante/{idRestaurante}")
    public List<VotoOcasion> mios(@PathVariable("idRestaurante") int idRestaurante, HttpSession session) {
        Usuario u = sesion.requerir(session);
        return repo.findByUsuarioYRestaurante(u.getIdUsuario(), idRestaurante);
    }
}
