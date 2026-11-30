package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.FavoritosPorRestaurante;
import com.app.sabrosometro.model.PlatoCaro;
import com.app.sabrosometro.model.PlatoSobrePromedio;
import com.app.sabrosometro.model.UsuarioActivo;
import com.app.sabrosometro.repository.ReporteRepository;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Preguntas de negocio (solo lectura). Exigen sesión; la P10 muestra nombres de usuarios y es solo del administrador.
 *   GET /reportes/favoritos-por-restaurante        → P5
 *   GET /reportes/favoritos-por-restaurante/{id}   → P5 de un restaurante (contador del ícono de favoritos)
 *   GET /reportes/platos-mas-caros            → P8
 *   GET /reportes/platos-sobre-promedio       → P9
 *   GET /reportes/usuarios-mas-activos        → P10 (administrador)
 */
@RestController
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteRepository repo;
    private final SesionService sesion;

    public ReporteController(ReporteRepository repo, SesionService sesion) {
        this.repo = repo;
        this.sesion = sesion;
    }

    @GetMapping("/favoritos-por-restaurante")
    public List<FavoritosPorRestaurante> p5() {
        return repo.favoritosPorRestaurante();
    }

    @GetMapping("/favoritos-por-restaurante/{idRestaurante}")
    public ResponseEntity<FavoritosPorRestaurante> p5Restaurante(@PathVariable("idRestaurante") int idRestaurante) {
        return repo.favoritosDeRestaurante(idRestaurante)
                   .map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/platos-mas-caros")
    public List<PlatoCaro> p8() {
        return repo.platosMasCaros();
    }

    @GetMapping("/platos-sobre-promedio")
    public List<PlatoSobrePromedio> p9() {
        return repo.platosSobrePromedioDeSuRestaurante();
    }

    @GetMapping("/usuarios-mas-activos")
    public List<UsuarioActivo> p10(HttpSession session) {
        sesion.exigirRol(session, "administrador");
        return repo.usuariosMasActivos();
    }
}
