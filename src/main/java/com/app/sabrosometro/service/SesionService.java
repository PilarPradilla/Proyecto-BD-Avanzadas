package com.app.sabrosometro.service;

import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Sesión HTTP del servidor. Guarda SOLO el id del usuario y lo vuelve a leer de la BD
 * en cada petición, así un cambio de rol o una suspensión surte efecto de inmediato.
 * El cliente nunca envía "quién es": lo decide el servidor (evita suplantación).
 *
 * requerir(...) tiene dos sobrecargas porque los controladores reciben
 * HttpSession (Reseña, VotoOcasion, ...) y el interceptor recibe HttpServletRequest.
 */
@Service
public class SesionService {

    private static final String ATRIBUTO_SESION  = "idUsuario";
    private static final String ATRIBUTO_REQUEST = "usuarioActual";   // caché por petición

    private final UsuarioRepository repo;

    public SesionService(UsuarioRepository repo) {
        this.repo = repo;
    }

    /** Abre sesión nueva (descarta la anterior para evitar session fixation). */
    public void iniciar(HttpServletRequest req, Usuario usuario) {
        HttpSession vieja = req.getSession(false);
        if (vieja != null) vieja.invalidate();
        req.getSession(true).setAttribute(ATRIBUTO_SESION, usuario.getIdUsuario());
    }

    public void cerrar(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
    }

    /** Usuario de la sesión, o 401 si no hay; 403 si su cuenta fue suspendida. */
    public Usuario requerir(HttpServletRequest req) {
        Object cacheado = req.getAttribute(ATRIBUTO_REQUEST);
        if (cacheado instanceof Usuario enCache) return enCache;
        Usuario cargado = cargar(req.getSession(false));
        req.setAttribute(ATRIBUTO_REQUEST, cargado);
        return cargado;
    }

    /** Igual que la anterior, para los controladores que reciben HttpSession. */
    public Usuario requerir(HttpSession session) {
        return cargar(session);
    }

    /** Exige que el usuario de la sesión tenga alguno de los roles dados. */
    public Usuario exigirRol(HttpSession session, String... roles) {
        Usuario u = cargar(session);
        for (String rol : roles) {
            if (rol.equals(u.getRol())) return u;
        }
        throw new PermisoException("Tu rol (" + u.getRol() + ") no tiene permiso para esta operación");
    }

    private Usuario cargar(HttpSession s) {
        Object id = (s == null) ? null : s.getAttribute(ATRIBUTO_SESION);
        if (!(id instanceof Integer idUsuario)) {
            throw new NoAutenticadoException("Debes iniciar sesión");
        }
        Usuario u = repo.findById(idUsuario).orElse(null);
        if (u == null) {
            s.invalidate();
            throw new NoAutenticadoException("Tu sesión ya no es válida");
        }
        if (!"activo".equals(u.getEstado())) {
            s.invalidate();
            throw new PermisoException("Tu cuenta está suspendida");
        }
        return u;
    }
}