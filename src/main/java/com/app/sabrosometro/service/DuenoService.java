package com.app.sabrosometro.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.HistorialPrecioVista;
import com.app.sabrosometro.model.PlatoSobrePromedio;
import com.app.sabrosometro.model.Restaurante;
import com.app.sabrosometro.model.RestauranteDueno;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.DuenoRepository;
import com.app.sabrosometro.repository.ReporteRepository;
import com.app.sabrosometro.repository.RestauranteRepository;

/**
 * Módulo del dueño: "cada actor accede únicamente al módulo que le corresponde" (alcance, Entrega 1).
 * El dueño solo ve el historial de SUS restaurantes; el administrador, el de cualquiera.
 */
@Service
public class DuenoService {

    private final DuenoRepository repo;
    private final RestauranteRepository restaurantes;
    private final ReporteRepository reportes;

    public DuenoService(DuenoRepository repo, RestauranteRepository restaurantes, ReporteRepository reportes) {
        this.repo = repo;
        this.restaurantes = restaurantes;
        this.reportes = reportes;
    }

    public List<RestauranteDueno> misRestaurantes(Usuario actor) {
        return repo.findRestaurantes(actor.getIdUsuario());
    }

    /** RNF-06: consulta del historial de precios con control de propiedad. */
    public List<HistorialPrecioVista> historial(int idRestaurante, Usuario actor) {
        Restaurante r = restaurantes.findById(idRestaurante)
                .orElseThrow(() -> new NegocioException("El restaurante " + idRestaurante + " no existe"));
        boolean admin = "administrador".equals(actor.getRol());
        boolean suyo = r.getIdDueno() != null && r.getIdDueno() == actor.getIdUsuario();
        if (!admin && !suyo) {
            throw new PermisoException("Solo puedes ver el historial de tu propio restaurante");
        }
        return repo.findHistorial(idRestaurante);
    }

    /** P9: platos más caros que el promedio de SU restaurante, con control de propiedad. */
    public List<PlatoSobrePromedio> platosSobrePromedio(int idRestaurante, Usuario actor) {
        Restaurante r = restaurantes.findById(idRestaurante)
                .orElseThrow(() -> new NegocioException("El restaurante " + idRestaurante + " no existe"));
        boolean admin = "administrador".equals(actor.getRol());
        boolean suyo = r.getIdDueno() != null && r.getIdDueno() == actor.getIdUsuario();
        if (!admin && !suyo) {
            throw new PermisoException("Solo puedes consultar los platos de tu propio restaurante");
        }
        return reportes.platosSobrePromedioDeRestaurante(idRestaurante);
    }
}
