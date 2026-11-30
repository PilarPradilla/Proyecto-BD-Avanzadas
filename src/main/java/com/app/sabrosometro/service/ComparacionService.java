package com.app.sabrosometro.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.ComparacionRestaurante;
import com.app.sabrosometro.repository.ComparacionRepository;

/** Comparar entre 2 y 4 restaurantes (más de 4 columnas no caben legibles en pantalla). */
@Service
public class ComparacionService {

    public static final int MINIMO = 2;
    public static final int MAXIMO = 4;

    private final ComparacionRepository repo;

    public ComparacionService(ComparacionRepository repo) {
        this.repo = repo;
    }

    /** Devuelve los restaurantes en el MISMO orden en que se pidieron. */
    public List<ComparacionRestaurante> comparar(List<Integer> ids) {
        List<Integer> unicos = (ids == null) ? List.of()
                : ids.stream().filter(Objects::nonNull).distinct().toList();
        if (unicos.size() < MINIMO) {
            throw new NegocioException("Elige al menos " + MINIMO + " restaurantes distintos para comparar");
        }
        if (unicos.size() > MAXIMO) {
            throw new NegocioException("Puedes comparar como máximo " + MAXIMO + " restaurantes a la vez");
        }
        Map<Integer, ComparacionRestaurante> porId = new LinkedHashMap<>();
        repo.comparar(unicos).forEach(c -> porId.put(c.idRestaurante(), c));
        if (porId.size() != unicos.size()) {
            throw new NegocioException("Alguno de los restaurantes elegidos no existe");
        }
        return unicos.stream().map(porId::get).toList();
    }
}
