package com.app.sabrosometro.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.sabrosometro.model.ComentarioRequest;
import com.app.sabrosometro.model.ComentarioVista;
import com.app.sabrosometro.model.MiCalificacion;
import com.app.sabrosometro.model.PlatoCalificacionRequest;
import com.app.sabrosometro.model.PlatoResumen;
import com.app.sabrosometro.model.ResenaRequest;
import com.app.sabrosometro.model.ResenaResponse;
import com.app.sabrosometro.repository.PlatoRepository;
import com.app.sabrosometro.repository.ResenaRepository;
import com.app.sabrosometro.repository.RestauranteRepository;

/**
 * Casos de uso de reseñas: RF-07 (registrar reseña), RF-18 (modificar calificación), comentarios
 * sueltos y notas de platos.
 *
 * Cada caso de uso de escritura es UNA transacción: Spring hace BEGIN al entrar, COMMIT si el método
 * termina bien y ROLLBACK si lanza una RuntimeException. Así la calificación, el comentario y el promedio
 * del restaurante (trigger RN-13) se guardan juntos o no se guardan.
 */
@Service
public class ResenaService {

    /** Largo máximo de un comentario suelto (decisión de la app; la columna es TEXT sin límite). */
    private static final int COMENTARIO_MAXIMO = 1000;

    private final ResenaRepository resenas;
    private final RestauranteRepository restaurantes;
    private final PlatoRepository platos;

    public ResenaService(ResenaRepository resenas, RestauranteRepository restaurantes, PlatoRepository platos) {
        this.resenas = resenas;
        this.restaurantes = restaurantes;
        this.platos = platos;
    }

    // ── RF-07 y RF-18 ──────────────────────────────────────────────────

    @Transactional
    public ResenaResponse registrar(ResenaRequest r) {
        validarCriterios(r);
        impedirAutocalificacion(r.idUsuario(), r.idRestaurante());
        resenas.registrar(r);
        return resumen(r.idRestaurante(), "Reseña registrada");
    }

    @Transactional
    public ResenaResponse modificar(ResenaRequest r) {
        validarCriterios(r);
        impedirAutocalificacion(r.idUsuario(), r.idRestaurante());
        resenas.modificar(r);
        return resumen(r.idRestaurante(), "Calificación modificada");
    }

    public Optional<MiCalificacion> miCalificacion(int idUsuario, int idRestaurante) {
        return resenas.findMiCalificacion(idUsuario, idRestaurante);
    }

    // ── Comentarios ────────────────────────────────────────────────────

    public List<ComentarioVista> comentarios(int idRestaurante) {
        return resenas.findComentarios(idRestaurante);
    }

    @Transactional
    public ComentarioVista comentar(int idUsuario, ComentarioRequest r) {
        String texto = (r.texto() == null) ? "" : r.texto().trim();
        if (texto.isEmpty()) {
            throw new NegocioException("El comentario no puede estar vacío");
        }
        if (texto.length() > COMENTARIO_MAXIMO) {
            throw new NegocioException("El comentario no puede pasar de " + COMENTARIO_MAXIMO + " caracteres");
        }
        if (restaurantes.findById(r.idRestaurante()).isEmpty()) {
            throw new NegocioException("El restaurante " + r.idRestaurante() + " no existe");
        }
        return resenas.insertComentario(idUsuario, r.idRestaurante(), texto);
    }

    // ── Platos ─────────────────────────────────────────────────────────

    public List<PlatoResumen> resumenPlatos(int idUsuario, int idRestaurante) {
        return resenas.findResumenPlatos(idUsuario, idRestaurante);
    }

    /** RN-09: nota de 1 a 5. Crea mi nota o la cambia si ya existía. */
    @Transactional
    public void calificarPlato(int idUsuario, int idPlato, PlatoCalificacionRequest r) {
        if (r.puntuacion() < 1 || r.puntuacion() > 5) {
            throw new NegocioException("La puntuación del plato debe ser un entero entre 1 y 5");
        }
        var plato = platos.findById(idPlato)
                .orElseThrow(() -> new NegocioException("El plato " + idPlato + " no existe"));
        impedirAutocalificacion(idUsuario, plato.getIdRestaurante());
        String comentario = (r.comentario() == null || r.comentario().isBlank()) ? null : r.comentario().trim();
        resenas.upsertCalificacionPlato(idUsuario, idPlato, r.puntuacion(), comentario);
    }

    // ── Apoyo ──────────────────────────────────────────────────────────

    /**
     * RN-08: criterios entre 1 y 5. La base ya lo valida, pero con un valor fuera del rango
     * de SMALLINT (por ejemplo 70000) fallaría con un error genérico; aquí se responde 400 claro.
     */
    private void validarCriterios(ResenaRequest r) {
        if (r.idRestaurante() == null) {
            throw new NegocioException("Falta el idRestaurante");
        }
        if (r.sabor() == null || r.atencionCliente() == null || r.ambiente() == null || r.limpieza() == null) {
            throw new NegocioException(
                    "Faltan criterios: sabor, atencionCliente, ambiente y limpieza son obligatorios (enteros de 1 a 5)");
        }
        if (fuera(r.sabor()) || fuera(r.atencionCliente())
                || fuera(r.ambiente()) || fuera(r.limpieza())) {
            throw new NegocioException(String.format(
                    "Los criterios deben ser enteros entre 1 y 5 (sabor=%d, atención=%d, ambiente=%d, limpieza=%d)",
                    r.sabor(), r.atencionCliente(), r.ambiente(), r.limpieza()));
        }
    }

    private static boolean fuera(int criterio) {
        return criterio < 1 || criterio > 5;
    }

    /**
     * Un dueño no califica su propio restaurante ni sus propios platos: inflaría su promedio.
     * (Regla agregada en la auditoría; si el profesor no la pide, basta con borrar las dos llamadas.)
     */
    private void impedirAutocalificacion(int idUsuario, int idRestaurante) {
        restaurantes.findById(idRestaurante).ifPresent(rest -> {
            if (rest.getIdDueno() != null && rest.getIdDueno() == idUsuario) {
                throw new PermisoException("No puedes calificar tu propio restaurante");
            }
        });
    }

    /** El promedio ya recalculado por el trigger RN-13, leído dentro de la misma transacción. */
    private ResenaResponse resumen(int idRestaurante, String mensaje) {
        var rest = restaurantes.findById(idRestaurante).orElseThrow(
                () -> new NegocioException("El restaurante " + idRestaurante + " no existe"));
        return new ResenaResponse(mensaje, idRestaurante,
                rest.getPromedioGeneral(), rest.getTotalCalificaciones());
    }
}
