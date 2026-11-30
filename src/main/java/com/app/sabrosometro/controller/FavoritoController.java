package com.app.sabrosometro.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.Favorito;
import com.app.sabrosometro.model.FavoritoRequest;
import com.app.sabrosometro.model.Restaurante;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.FavoritoRepository;
import com.app.sabrosometro.repository.RestauranteRepository;
import com.app.sabrosometro.service.NegocioException;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Lista personal (RF-17, RN-11). El dueño de la lista es SIEMPRE el usuario de la sesión.
 *
 * Del usuario (cliente o dueño):
 *   GET    /favorito/mios                  → mis restaurantes (favoritos y por visitar)  200
 *   GET    /favorito/restaurante/{id}      → cómo está ese restaurante en mi lista       200 · 404
 *   POST   /favorito + JSON                → agregar                                     201 · 400 · 409
 *   PUT    /favorito/restaurante/{id}      → pasar de favorito a por_visitar y viceversa 200 · 404
 *   DELETE /favorito/restaurante/{id}      → quitar de mi lista                          204 · 404
 *
 * Solo administrador (consulta/soporte, ver SeguridadInterceptor):
 *   GET /favorito · GET /favorito/{id} · GET /favorito/usuario/{id} · PUT/DELETE /favorito/{id}
 */
@RestController
@RequestMapping("/favorito")
public class FavoritoController {

    private static final Set<String> TIPOS = Set.of("favorito", "por_visitar");

    private final FavoritoRepository repo;
    private final RestauranteRepository restaurantes;
    private final SesionService sesion;

    public FavoritoController(FavoritoRepository repo, RestauranteRepository restaurantes,
                              SesionService sesion) {
        this.repo = repo;
        this.restaurantes = restaurantes;
        this.sesion = sesion;
    }

    // ── Del usuario en sesión ─────────────────────────────────────────

    /** Sin parámetro: todos mis restaurantes guardados. Con ?tipo=favorito o ?tipo=por_visitar: solo esa lista. */
    @GetMapping("/mios")
    public List<Restaurante> mios(@RequestParam(value = "tipo", required = false) String tipo,
                                  HttpSession session) {
        Usuario u = sesion.requerir(session);
        if (tipo == null || tipo.isBlank()) {
            return restaurantes.findFavoritosDeUsuario(u.getIdUsuario());
        }
        validarTipo(tipo);
        return restaurantes.findFavoritosDeUsuario(u.getIdUsuario(), tipo);
    }

    @GetMapping("/restaurante/{idRestaurante}")
    public ResponseEntity<Favorito> deRestaurante(@PathVariable("idRestaurante") int idRestaurante,
                                                  HttpSession session) {
        Usuario u = sesion.requerir(session);
        return repo.findByUsuarioYRestaurante(u.getIdUsuario(), idRestaurante)
                   .map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> agregar(@RequestBody FavoritoRequest req, HttpSession session) {
        Usuario u = sesion.requerir(session);
        String tipo = (req.tipoLista() == null || req.tipoLista().isBlank()) ? "favorito" : req.tipoLista();
        validarTipo(tipo);
        if (req.idRestaurante() == null) {
            throw new NegocioException("Falta el idRestaurante");
        }
        if (restaurantes.findById(req.idRestaurante()).isEmpty()) {
            throw new NegocioException("El restaurante " + req.idRestaurante() + " no existe");
        }
        Favorito f = new Favorito();
        f.setIdUsuario(u.getIdUsuario());             // se ignora cualquier idUsuario del cliente
        f.setIdRestaurante(req.idRestaurante());
        f.setTipoLista(tipo);
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(repo.insert(f));
        } catch (DuplicateKeyException e) {           // RN-11
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ese restaurante ya está en tu lista"));
        }
    }

    @PutMapping("/restaurante/{idRestaurante}")
    public ResponseEntity<Void> cambiarTipo(@PathVariable("idRestaurante") int idRestaurante,
                                            @RequestBody FavoritoRequest req, HttpSession session) {
        Usuario u = sesion.requerir(session);
        validarTipo(req.tipoLista());
        return repo.updateTipo(u.getIdUsuario(), idRestaurante, req.tipoLista()) == 0
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok().build();
    }

    @DeleteMapping("/restaurante/{idRestaurante}")
    public ResponseEntity<Void> quitar(@PathVariable("idRestaurante") int idRestaurante,
                                       HttpSession session) {
        Usuario u = sesion.requerir(session);
        return repo.deleteByUsuarioYRestaurante(u.getIdUsuario(), idRestaurante) == 0
                ? ResponseEntity.notFound().build()
                : ResponseEntity.noContent().build();
    }

    // ── Solo administrador ────────────────────────────────────────────

    @GetMapping
    public List<Favorito> listar() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Favorito> obtener(@PathVariable("id") int id) {
        return repo.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{idUsuario}")
    public List<Favorito> porUsuario(@PathVariable("idUsuario") int idUsuario) {
        return repo.findByUsuario(idUsuario);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Favorito> actualizar(@PathVariable("id") int id, @RequestBody Favorito f) {
        validarTipo(f.getTipoLista());
        if (repo.update(id, f) == 0) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(repo.findById(id).orElseThrow());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") int id) {
        return repo.delete(id) == 0 ? ResponseEntity.notFound().build() : ResponseEntity.noContent().build();
    }

    private static void validarTipo(String tipo) {
        if (tipo == null || !TIPOS.contains(tipo)) {
            throw new NegocioException("tipoLista debe ser 'favorito' o 'por_visitar'");
        }
    }
}