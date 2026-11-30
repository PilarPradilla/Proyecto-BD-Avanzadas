package com.app.sabrosometro.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.FiltroRestaurantes;
import com.app.sabrosometro.model.RestauranteResumen;
import com.app.sabrosometro.repository.BusquedaRestauranteRepository;

/** Valida y normaliza los filtros antes de consultar (rangos, listas blancas, tamaños). */
@Service
public class BusquedaService {

    private static final Set<String> CRITERIOS = Set.of("general", "sabor", "atencion", "ambiente", "limpieza");
    private static final Set<String> ORDENES   = Set.of("nombre", "calificacion", "precio_asc", "precio_desc");
    private static final int MAX_TEXTO = 100;
    private static final int MAX_LISTA = 50;

    private final BusquedaRestauranteRepository repo;

    public BusquedaService(BusquedaRestauranteRepository repo) {
        this.repo = repo;
    }

    public List<RestauranteResumen> buscar(String texto, List<String> tipos, List<String> zonas,
                                           List<Integer> ocasiones, String criterio,
                                           BigDecimal minCalif, BigDecimal precioMin,
                                           BigDecimal precioMax, String orden) {

        String t = (texto == null) ? null : texto.trim();
        if (t != null && t.length() > MAX_TEXTO) {
            throw new NegocioException("El texto de búsqueda no puede superar " + MAX_TEXTO + " caracteres");
        }
        limitar(tipos, "tipos de comida");
        limitar(zonas, "zonas");
        limitar(ocasiones, "ocasiones");

        String crit = (criterio == null || criterio.isBlank()) ? "general" : criterio.trim().toLowerCase();
        if (!CRITERIOS.contains(crit)) {
            throw new NegocioException("criterio debe ser general, sabor, atencion, ambiente o limpieza");
        }
        if (minCalif != null && (minCalif.signum() < 0 || minCalif.compareTo(BigDecimal.valueOf(5)) > 0)) {
            throw new NegocioException("La calificación mínima debe estar entre 0 y 5");
        }
        if (precioMin != null && precioMin.signum() < 0) {
            throw new NegocioException("El precio mínimo no puede ser negativo");
        }
        if (precioMax != null && precioMax.signum() < 0) {
            throw new NegocioException("El precio máximo no puede ser negativo");
        }
        if (precioMin != null && precioMax != null && precioMin.compareTo(precioMax) > 0) {
            throw new NegocioException("El precio mínimo no puede ser mayor que el máximo");
        }
        String ord = (orden == null || orden.isBlank()) ? "nombre" : orden.trim().toLowerCase();
        if (!ORDENES.contains(ord)) {
            throw new NegocioException("orden debe ser nombre, calificacion, precio_asc o precio_desc");
        }

        return repo.buscar(new FiltroRestaurantes(t, tipos, zonas, ocasiones, crit,
                                                  minCalif, precioMin, precioMax, ord));
    }

    private static void limitar(List<?> lista, String que) {
        if (lista != null && lista.size() > MAX_LISTA) {
            throw new NegocioException("Demasiados " + que + " seleccionados (máximo " + MAX_LISTA + ")");
        }
    }
}