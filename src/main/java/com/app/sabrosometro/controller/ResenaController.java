package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.ComentarioRequest;
import com.app.sabrosometro.model.ComentarioVista;
import com.app.sabrosometro.model.MiCalificacion;
import com.app.sabrosometro.model.PlatoCalificacionRequest;
import com.app.sabrosometro.model.PlatoResumen;
import com.app.sabrosometro.model.ResenaRequest;
import com.app.sabrosometro.model.ResenaResponse;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.service.ResenaService;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Reseñas (todas exigen sesión). El usuario que escribe es SIEMPRE el de la sesión:
 * el "idUsuario" que venga en un JSON se ignora, así nadie puede opinar a nombre de otro.
 *
 *   POST /resenas + JSON                         → RF-07 registrar reseña completa       201 · 400
 *   PUT  /resenas + JSON                         → RF-18 modificar mi calificación       200 · 400
 *   GET  /resenas/mia/restaurante/{id}           → mi calificación de ese restaurante    200 · 404
 *   GET  /resenas/restaurante/{id}               → comentarios visibles                  200
 *   POST /resenas/comentario + JSON              → comentario suelto                     201 · 400
 *   GET  /resenas/platos/restaurante/{id}        → promedio, total y mi nota por plato   200
 *   PUT  /resenas/platos/{idPlato} + JSON        → mi nota de un plato (crea o cambia)   204 · 400
 *
 * 400 = regla de negocio (criterio fuera de 1..5, usuario suspendido, ya calificó, restaurante inexistente...).
 */
@RestController
@RequestMapping("/resenas")
public class ResenaController {

    private final ResenaService servicio;
    private final SesionService sesion;

    public ResenaController(ResenaService servicio, SesionService sesion) {
        this.servicio = servicio;
        this.sesion = sesion;
    }

    @PostMapping
    public ResponseEntity<ResenaResponse> registrar(@RequestBody ResenaRequest req, HttpSession session) {
        Usuario u = sesion.requerir(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrar(conUsuario(req, u)));
    }

    @PutMapping
    public ResponseEntity<ResenaResponse> modificar(@RequestBody ResenaRequest req, HttpSession session) {
        Usuario u = sesion.requerir(session);
        return ResponseEntity.ok(servicio.modificar(conUsuario(req, u)));
    }

    @GetMapping("/mia/restaurante/{idRestaurante}")
    public ResponseEntity<MiCalificacion> mia(@PathVariable("idRestaurante") int idRestaurante,
                                              HttpSession session) {
        Usuario u = sesion.requerir(session);
        return servicio.miCalificacion(u.getIdUsuario(), idRestaurante)
                       .map(ResponseEntity::ok)
                       .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/restaurante/{idRestaurante}")
    public List<ComentarioVista> comentarios(@PathVariable("idRestaurante") int idRestaurante) {
        return servicio.comentarios(idRestaurante);
    }

    @PostMapping("/comentario")
    public ResponseEntity<ComentarioVista> comentar(@RequestBody ComentarioRequest req, HttpSession session) {
        Usuario u = sesion.requerir(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.comentar(u.getIdUsuario(), req));
    }

    @GetMapping("/platos/restaurante/{idRestaurante}")
    public List<PlatoResumen> platos(@PathVariable("idRestaurante") int idRestaurante, HttpSession session) {
        Usuario u = sesion.requerir(session);
        return servicio.resumenPlatos(u.getIdUsuario(), idRestaurante);
    }

    @PutMapping("/platos/{idPlato}")
    public ResponseEntity<Void> calificarPlato(@PathVariable("idPlato") int idPlato,
                                               @RequestBody PlatoCalificacionRequest req,
                                               HttpSession session) {
        Usuario u = sesion.requerir(session);
        servicio.calificarPlato(u.getIdUsuario(), idPlato, req);
        return ResponseEntity.noContent().build();
    }

    private static ResenaRequest conUsuario(ResenaRequest r, Usuario u) {
        return new ResenaRequest(u.getIdUsuario(), r.idRestaurante(),
                r.sabor(), r.atencionCliente(), r.ambiente(), r.limpieza(), r.comentario());
    }
}
