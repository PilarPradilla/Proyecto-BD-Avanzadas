package com.app.sabrosometro.config;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.service.PermisoException;
import com.app.sabrosometro.service.SesionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * RNF-02: control de acceso por rol en la capa de aplicación.
 * Se evalúa la PRIMERA regla cuya ruta y método coinciden; si ninguna coincide,
 * basta con tener sesión. La propiedad de los datos (que un dueño edite SOLO su
 * restaurante, que un cliente vea SOLO su perfil) se verifica además en los servicios.
 */
@Component
public class SeguridadInterceptor implements HandlerInterceptor {

    private static final String CLIENTE = "cliente";
    private static final String DUENO   = "dueño";
    private static final String ADMIN   = "administrador";

    private static final Set<String> LECTURA = Set.of("GET", "HEAD", "OPTIONS");

    /** metodos == null → cualquier método; roles vacío → solo exige sesión. */
    private record Regla(Set<String> metodos, String ruta, Set<String> roles) {
        boolean aplica(String metodo, String uri, AntPathMatcher m) {
            return (metodos == null || metodos.contains(metodo)) && m.match(ruta, uri);
        }
    }

    private static Regla r(String ruta, String... roles) { return new Regla(null, ruta, Set.of(roles)); }
    private static Regla r(Set<String> metodos, String ruta, String... roles) {
        return new Regla(metodos, ruta, Set.of(roles));
    }
    private static final Set<String> ESCRITURA = Set.of("POST", "PUT", "PATCH", "DELETE");

    private static final List<Regla> REGLAS = List.of(
        // ── Usuarios: solo el administrador; cada quien puede leer su propio perfil,
        //    cambiar su contraseña y subir su foto (el controller compara el id con el de la sesión).
        r(Set.of("GET"),  "/usuarios/{id:\\d+}"),
        r(Set.of("PUT"),  "/usuarios/{id:\\d+}/contrasena"),
        r(Set.of("POST"), "/usuarios/{id:\\d+}/foto"),
        r("/usuarios", ADMIN), r("/usuarios/**", ADMIN),

        // ── Restaurantes: crear/eliminar solo admin; editar admin o dueño (RF-11, RF-14)
        r(Set.of("POST", "DELETE"), "/restaurantes/**", ADMIN),
        r(Set.of("PUT"), "/restaurantes/{id}", ADMIN, DUENO),
        r("/restaurantes-con-menu/**", ADMIN),                       // RF-10

        // ── Platos: admin o dueño (RF-12, 13, 15, 16); el servicio valida que sea SU restaurante
        r(ESCRITURA, "/platos/**", ADMIN, DUENO),
        // El historial crudo trae TODOS los restaurantes: solo el administrador. El dueño consulta el de
        // sus restaurantes por GET /dueno/restaurantes/{id}/historial (DuenoService verifica la propiedad).
        r("/historial-precio/**", ADMIN),                            // RNF-06
        r("/dueno/**", ADMIN, DUENO),                                // panel del dueño
        // ── Moderación (RF-09): comentarios ocultos y datos de usuarios, solo el administrador
        r("/admin/**", ADMIN),
        // ── Reportes (P5, P8, P9, P10): cualquiera con sesión, salvo P10 (muestra nombres de usuarios)
        r(Set.of("GET"), "/reportes/usuarios-mas-activos", ADMIN),

        // ── Ocasiones: solo admin escribe
        r(ESCRITURA, "/ocasion/**", ADMIN),

        // ── CRUD "crudo" de tablas: expone idUsuario en el cuerpo y comentarios ocultos.
        //    Los clientes usan /resenas, /favorito/restaurante y /votos-ocasion.
        r("/comentario/**", ADMIN),
        r(ESCRITURA, "/calificacion-restaurante/**", ADMIN),
        r(ESCRITURA, "/calificacion-plato/**", ADMIN),

        // ── Favoritos, reseñas y votos son funciones del CLIENTE: ni el administrador ni el dueño las usan
        r(ESCRITURA, "/favorito", CLIENTE),
        r(Set.of("GET"), "/favorito/mios", CLIENTE),
        r("/favorito/restaurante/**", CLIENTE),
        r("/favorito/**", ADMIN),

        // ── Reseñas, calificaciones de plato y votos de ocasión
        r(Set.of("PATCH"), "/resenas/comentario/{id}/visible", ADMIN),   // moderación (OE-5)
        r(ESCRITURA, "/resenas/**", CLIENTE),
        r(ESCRITURA, "/votos-ocasion/**", CLIENTE)
    );

    private final SesionService sesion;
    private final AntPathMatcher matcher = new AntPathMatcher();

    public SeguridadInterceptor(SesionService sesion) {
        this.sesion = sesion;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if ("OPTIONS".equals(req.getMethod())) return true;

        Usuario actual = sesion.requerir(req);   // 401 si no hay sesión / 403 si está suspendido

        String uri = req.getRequestURI();
        for (Regla regla : REGLAS) {
            if (regla.aplica(req.getMethod(), uri, matcher)) {
                if (!regla.roles().isEmpty() && !regla.roles().contains(actual.getRol())) {
                    throw new PermisoException("Tu rol (" + actual.getRol()
                            + ") no tiene permiso para esta operación");
                }
                return true;
            }
        }
        return true;   // sin regla específica: basta con estar autenticado
    }
}