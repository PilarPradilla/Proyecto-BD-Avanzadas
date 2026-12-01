package com.app.sabrosometro.service;

import java.time.LocalTime;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.Restaurante;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.RestauranteRepository;
import com.app.sabrosometro.repository.UsuarioRepository;

/**
 * Gestión de restaurantes por rol:
 *   Administrador (RF-11): crea y modifica TODO el restaurante.
 *   Dueño         (RF-14): modifica SOLO su restaurante y SOLO nombre, dirección, horario y
 *                          teléfono. No puede cambiar de dueño, tipo de comida ni zona.
 */
@Service
public class RestauranteService {

    private final RestauranteRepository repo;
    private final UsuarioRepository usuarios;

    public RestauranteService(RestauranteRepository repo, UsuarioRepository usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    /** Alta directa (sin menú) por el administrador. */
    public Restaurante crear(Restaurante r) {
        validarDatos(r, true);
        validarDueno(r.getIdDueno());
        try {
            return repo.save(r);
        } catch (DuplicateKeyException e) {
            throw new ConflictoException("Ya existe un restaurante con ese nombre en esa dirección");
        }
    }

    /** @return vacío si el restaurante no existe. */
    public Optional<Restaurante> actualizar(int id, Restaurante datos, Usuario actor) {
        Restaurante actual = repo.findById(id).orElse(null);
        if (actual == null) return Optional.empty();

        Restaurante nuevo = new Restaurante();
        if ("administrador".equals(actor.getRol())) {
            validarDatos(datos, true);
            validarDueno(datos.getIdDueno());
            nuevo.setIdDueno(datos.getIdDueno());
            nuevo.setTipoComida(datos.getTipoComida());
            nuevo.setZona(datos.getZona());
        } else if ("dueño".equals(actor.getRol())) {
            if (actual.getIdDueno() == null || actual.getIdDueno() != actor.getIdUsuario()) {
                throw new PermisoException("Solo puedes modificar tu propio restaurante");
            }
            validarDatos(datos, false);
            nuevo.setIdDueno(actual.getIdDueno());          // inmodificable por el dueño
            nuevo.setTipoComida(actual.getTipoComida());
            nuevo.setZona(actual.getZona());
        } else {
            throw new PermisoException("Tu rol no puede modificar restaurantes");
        }
        nuevo.setNombre(datos.getNombre().trim());
        nuevo.setDireccion(datos.getDireccion().trim());
        nuevo.setTelefono(vacio(datos.getTelefono()) ? null : datos.getTelefono().trim());
        nuevo.setHoraApertura(datos.getHoraApertura());
        nuevo.setHoraCierre(datos.getHoraCierre());

        try {
            repo.update(id, nuevo);
        } catch (DuplicateKeyException e) {
            throw new ConflictoException("Ya existe un restaurante con ese nombre en esa dirección");
        }
        return repo.findById(id);
    }

    // ── Validaciones ──────────────────────────────────────────────────
    private void validarDatos(Restaurante r, boolean completo) {
        if (r == null) throw new NegocioException("Faltan los datos del restaurante");
        if (vacio(r.getNombre()))    throw new NegocioException("El nombre es obligatorio");
        if (vacio(r.getDireccion())) throw new NegocioException("La dirección es obligatoria");
        if (completo && vacio(r.getTipoComida())) throw new NegocioException("El tipo de comida es obligatorio");
        if (completo && vacio(r.getZona()))       throw new NegocioException("La zona es obligatoria");
        LocalTime a = r.getHoraApertura(), c = r.getHoraCierre();
        if (a == null || c == null) throw new NegocioException("El horario de apertura y cierre es obligatorio");
        if (!c.isAfter(a)) throw new NegocioException("La hora de cierre debe ser posterior a la hora de apertura");
    }

    private void validarDueno(Integer idDueno) {
        if (idDueno == null) return;   // restaurante sin dueño asignado: permitido
        Usuario u = usuarios.findById(idDueno).orElse(null);
        if (u == null || !"dueño".equals(u.getRol())) {
            throw new NegocioException("El usuario " + idDueno + " no existe o no tiene rol dueño");
        }
    }

    private static boolean vacio(String s) { return s == null || s.trim().isEmpty(); }
}