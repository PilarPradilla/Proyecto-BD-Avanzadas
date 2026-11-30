package com.app.sabrosometro.service;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.Plato;
import com.app.sabrosometro.model.Restaurante;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.PlatoRepository;
import com.app.sabrosometro.repository.RestauranteRepository;

/**
 * Menú de un restaurante: RF-12, RF-13 (administrador) y RF-15, RF-16 (dueño de ESE restaurante).
 *
 * Punto clave de RN-15 / RNF-06: id_usuario_modifico lo fija SIEMPRE este servicio con el
 * usuario de la sesión. Si viniera del JSON podría ser nulo (el trigger fallaría porque
 * historial_precio_plato.id_usuario es NOT NULL) o falso (auditoría suplantada).
 */
@Service
public class PlatoService {

    private final PlatoRepository platos;
    private final RestauranteRepository restaurantes;

    public PlatoService(PlatoRepository platos, RestauranteRepository restaurantes) {
        this.platos = platos;
        this.restaurantes = restaurantes;
    }

    /** RF-12 / RF-15: registrar un plato con nombre, descripción y precio. */
    public Plato crear(Plato p, Usuario actor) {
        if (p == null) throw new NegocioException("Faltan los datos del plato");
        autorizar(p.getIdRestaurante(), actor);
        if (p.getNombre() == null || p.getNombre().isBlank()) {
            throw new NegocioException("El nombre del plato es obligatorio");
        }
        validarPrecio(p.getPrecio());                                  // RN-07 (el CHECK lo respalda)
        p.setNombre(p.getNombre().trim());
        p.setIdUsuarioModifico(actor.getIdUsuario());
        try {
            return platos.save(p);
        } catch (DuplicateKeyException e) {
            throw new ConflictoException("Ya existe un plato con ese nombre en este restaurante");
        }
    }

    /**
     * RF-13 / RF-16: modificar SOLO precio y descripción. El nombre y el restaurante se conservan
     * (así un dueño tampoco puede mover un plato al menú de otro restaurante).
     * @return vacío si el plato no existe.
     */
    public Optional<Plato> actualizar(int id, Plato datos, Usuario actor) {
        Plato actual = platos.findById(id).orElse(null);
        if (actual == null) return Optional.empty();
        autorizar(actual.getIdRestaurante(), actor);
        if (datos == null) throw new NegocioException("Faltan los datos del plato");
        validarPrecio(datos.getPrecio());

        actual.setPrecio(datos.getPrecio());
        actual.setDescripcion(datos.getDescripcion());
        actual.setIdUsuarioModifico(actor.getIdUsuario());             // → trigger RN-15
        platos.update(id, actual);
        return platos.findById(id);
    }

    /** @return false si el plato no existe. */
    public boolean eliminar(int id, Usuario actor) {
        Plato actual = platos.findById(id).orElse(null);
        if (actual == null) return false;
        autorizar(actual.getIdRestaurante(), actor);
        return platos.delete(id);
    }

    // ── Permisos ──────────────────────────────────────────────────────
    /** Admin: cualquier restaurante. Dueño: solo el suyo. Otro rol: nada. */
    private void autorizar(int idRestaurante, Usuario actor) {
        Restaurante r = restaurantes.findById(idRestaurante)
                .orElseThrow(() -> new NegocioException("El restaurante " + idRestaurante + " no existe"));
        if ("administrador".equals(actor.getRol())) return;
        if ("dueño".equals(actor.getRol()) && r.getIdDueno() != null
                && r.getIdDueno() == actor.getIdUsuario()) return;
        throw new PermisoException("Solo puedes gestionar el menú de tu propio restaurante");
    }

    private static void validarPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0) {
            throw new NegocioException("El precio debe ser mayor que cero");
        }
    }
}