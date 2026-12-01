package com.app.sabrosometro.service;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.sabrosometro.model.PlatoInicial;
import com.app.sabrosometro.model.RestauranteConMenuRequest;
import com.app.sabrosometro.repository.RestauranteRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * RF-10: registrar un restaurante junto con los platos iniciales de su menú en UNA sola operación.
 *
 * Reparto de trabajo (defensa en dos capas):
 *   - Este servicio valida lo que se puede decir en español y con 400: campos obligatorios, largos,
 *     horario, precios y platos repetidos.
 *   - El procedimiento pr_registrar_restaurante_con_menu hace lo que debe ser atómico: valida el dueño,
 *     rechaza el restaurante duplicado e inserta restaurante + platos en una sola transacción
 *     (si falla un plato, no queda ni el restaurante).
 */
@Service
public class RestauranteMenuService {

    private final RestauranteRepository repo;
    private final ObjectMapper mapper;

    public RestauranteMenuService(RestauranteRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Transactional
    public void registrar(RestauranteConMenuRequest r) {
        if (r == null) {
            throw new NegocioException("Faltan los datos del restaurante");
        }
        String nombre    = obligatorio(r.nombre(), "El nombre", 120);
        String tipo      = obligatorio(r.tipoComida(), "El tipo de comida", 60);
        String direccion = obligatorio(r.direccion(), "La dirección", 200);
        String zona      = obligatorio(r.zona(), "La zona", 60);
        String telefono  = (r.telefono() == null || r.telefono().isBlank()) ? null : r.telefono().trim();
        if (telefono != null && telefono.length() > 20) {
            throw new NegocioException("El teléfono no puede pasar de 20 caracteres");
        }
        LocalTime apertura = hora(r.horaApertura(), "apertura");
        LocalTime cierre   = hora(r.horaCierre(), "cierre");
        if (!cierre.isAfter(apertura)) {
            throw new NegocioException("La hora de cierre debe ser posterior a la hora de apertura");
        }

        List<PlatoInicial> platos = validarMenu(r.platos());

        try {
            repo.registrarConMenu(r.idDueno(), nombre, tipo, direccion, zona, telefono,
                    apertura.toString(), cierre.toString(), mapper.writeValueAsString(platos));
        } catch (tools.jackson.core.JacksonException e) {
            throw new NegocioException("No se pudo leer el menú enviado");
        }
    }

    /** Menú no vacío, cada plato con nombre y precio válido, sin nombres repetidos (UNIQUE restaurante+nombre). */
    private List<PlatoInicial> validarMenu(List<PlatoInicial> platos) {
        if (platos == null || platos.isEmpty()) {
            throw new NegocioException("El menú inicial debe tener al menos un plato");
        }
        Set<String> vistos = new HashSet<>();
        return platos.stream().map(p -> {
            if (p == null) {
                throw new NegocioException("Hay un plato vacío en el menú");
            }
            String nombre = obligatorio(p.nombre(), "El nombre de cada plato", 120);
            ValidacionPrecio.validar(p.precio(), "El plato " + nombre);
            if (!vistos.add(nombre)) {
                throw new NegocioException("El menú tiene el plato \"" + nombre + "\" repetido");
            }
            String descripcion = (p.descripcion() == null || p.descripcion().isBlank()) ? null : p.descripcion().trim();
            return new PlatoInicial(nombre, descripcion, p.precio());
        }).toList();
    }

    private static String obligatorio(String valor, String etiqueta, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new NegocioException(etiqueta + " es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new NegocioException(etiqueta + " no puede pasar de " + maximo + " caracteres");
        }
        return limpio;
    }

    private static LocalTime hora(String texto, String cual) {
        if (texto == null || texto.isBlank()) {
            throw new NegocioException("La hora de " + cual + " es obligatoria");
        }
        try {
            return LocalTime.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new NegocioException("La hora de " + cual + " no es válida (use HH:mm)");
        }
    }
}
