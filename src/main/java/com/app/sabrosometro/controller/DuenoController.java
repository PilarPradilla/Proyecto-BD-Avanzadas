package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.HistorialPrecioVista;
import com.app.sabrosometro.model.PlatoSobrePromedio;
import com.app.sabrosometro.model.RestauranteDueno;
import com.app.sabrosometro.service.DuenoService;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpSession;

/**
 * Panel del dueño (el interceptor deja pasar solo a dueño y administrador).
 *   GET /dueno/restaurantes                       → mis restaurantes con resumen       200
 *   GET /dueno/restaurantes/{id}/historial        → cambios de precio (RNF-06)         200 · 400 · 403
 *   GET /dueno/restaurantes/{id}/platos-sobre-promedio → platos más caros que el promedio de ese restaurante  200 · 400 · 403
 * La edición de datos y del menú reutiliza PUT /restaurantes/{id} y /platos (RF-14, 15, 16).
 */
@RestController
@RequestMapping("/dueno")
public class DuenoController {

    private final DuenoService service;
    private final SesionService sesion;

    public DuenoController(DuenoService service, SesionService sesion) {
        this.service = service;
        this.sesion = sesion;
    }

    @GetMapping("/restaurantes")
    public List<RestauranteDueno> misRestaurantes(HttpSession session) {
        return service.misRestaurantes(sesion.requerir(session));
    }

    @GetMapping("/restaurantes/{id}/historial")
    public List<HistorialPrecioVista> historial(@PathVariable("id") int id, HttpSession session) {
        return service.historial(id, sesion.requerir(session));
    }

    @GetMapping("/restaurantes/{id}/platos-sobre-promedio")
    public List<PlatoSobrePromedio> platosSobrePromedio(@PathVariable("id") int id, HttpSession session) {
        return service.platosSobrePromedio(id, sesion.requerir(session));
    }
}
