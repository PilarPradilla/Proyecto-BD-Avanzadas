package com.app.sabrosometro.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.app.sabrosometro.model.LoginRequest;
import com.app.sabrosometro.model.RegistroRequest;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.model.UsuarioDto;
import com.app.sabrosometro.model.UsuarioEdicionRequest;
import com.app.sabrosometro.model.UsuarioNuevoRequest;
import com.app.sabrosometro.repository.UsuarioRepository;

/** Reglas de usuarios: RF-01, RF-02, RN-02..RN-05, RNF-01 y gestión de cuentas del administrador. */
@Service
public class UsuarioService {

    private static final Set<String> ROLES   = Set.of("cliente", "dueño", "administrador");
    private static final Set<String> ESTADOS = Set.of("activo", "suspendido");
    private static final int CLAVE_MINIMA = 8;

    private final UsuarioRepository repo;
    private final BCryptPasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, BCryptPasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    // ── RF-01: registro público (siempre rol cliente, RN-05) ──────────────
    public UsuarioDto registrar(RegistroRequest req) {
        if (req == null) throw new NegocioException("Faltan los datos del registro");
        return UsuarioDto.de(crear(req.nombre(), req.correo(), req.contrasena(), "cliente", "activo"));
    }

    // ── RF-02: inicio de sesión ───────────────────────────────────────────
    /** Devuelve el usuario si las credenciales son correctas. Mensaje genérico a propósito. */
    public Usuario autenticar(LoginRequest req) {
        if (req == null || vacio(req.correo()) || vacio(req.contrasena())) {
            throw new NegocioException("Escribe tu correo y tu contraseña");
        }
        Usuario u = repo.findByCorreo(normalizar(req.correo())).orElse(null);
        if (u == null || !encoder.matches(req.contrasena(), u.getContrasenaHash())) {
            throw new NoAutenticadoException("Correo o contraseña incorrectos");
        }
        if (!"activo".equals(u.getEstado())) {
            throw new PermisoException("Tu cuenta está suspendida");
        }
        return u;
    }

    // ── Administración de cuentas ─────────────────────────────────────────
    public List<UsuarioDto> listar() {
        return repo.findAll().stream().map(UsuarioDto::de).toList();
    }

    public List<UsuarioDto> listarPorRol(String rol) {
        return repo.findByRol(rol).stream().map(UsuarioDto::de).toList();
    }

    public Optional<UsuarioDto> obtener(int id) {
        return repo.findById(id).map(UsuarioDto::de);
    }

    public UsuarioDto crearComoAdmin(UsuarioNuevoRequest req) {
        if (req == null) throw new NegocioException("Faltan los datos del usuario");
        String rol    = vacio(req.rol())    ? "cliente" : req.rol();
        String estado = vacio(req.estado()) ? "activo"  : req.estado();
        return UsuarioDto.de(crear(req.nombre(), req.correo(), req.contrasena(), rol, estado));
    }

    /** Edita datos, rol y estado. true si existía. El admin no puede quitarse su propio rol. */
    public Optional<UsuarioDto> editar(int id, UsuarioEdicionRequest req, Usuario admin) {
        if (req == null) throw new NegocioException("Faltan los datos del usuario");
        Usuario actual = repo.findById(id).orElse(null);
        if (actual == null) return Optional.empty();

        validarNombre(req.nombre());
        validarCorreo(req.correo());
        validarRol(req.rol());
        validarEstado(req.estado());
        protegerAdmin(id, req.rol(), req.estado(), admin);

        String correo = normalizar(req.correo());
        repo.findByCorreo(correo).filter(o -> o.getIdUsuario() != id).ifPresent(o -> {
            throw new ConflictoException("El correo ya está registrado");
        });

        Usuario cambios = new Usuario();
        cambios.setNombre(req.nombre().trim());
        cambios.setCorreo(correo);
        cambios.setRol(req.rol());
        cambios.setEstado(req.estado());
        repo.update(id, cambios);
        return repo.findById(id).map(UsuarioDto::de);
    }

    /** Suspender o reactivar una cuenta (actor Administrador de la Entrega 1). */
    public Optional<UsuarioDto> cambiarEstado(int id, String estado, Usuario admin) {
        validarEstado(estado);
        Usuario actual = repo.findById(id).orElse(null);
        if (actual == null) return Optional.empty();
        protegerAdmin(id, actual.getRol(), estado, admin);

        actual.setEstado(estado);
        repo.update(id, actual);
        return repo.findById(id).map(UsuarioDto::de);
    }

    public boolean eliminar(int id, Usuario admin) {
        if (admin.getIdUsuario() == id) {
            throw new NegocioException("No puedes eliminar tu propia cuenta");
        }
        return repo.delete(id);   // si tiene datos asociados, la FK ON DELETE RESTRICT responde 409
    }

    /** El propio usuario cambia su contraseña, confirmando la actual. */
    public void cambiarContrasena(int id, String actual, String nueva) {
        if (vacio(actual)) throw new NegocioException("Escribe tu contraseña actual");
        validarClave(nueva);                                   // mínimo 8
        Usuario u = repo.findById(id).orElseThrow(() -> new NegocioException("Usuario no encontrado"));
        if (!encoder.matches(actual, u.getContrasenaHash())) {
            throw new NegocioException("La contraseña actual es incorrecta");
        }
        repo.actualizarContrasena(id, encoder.encode(nueva));  // RNF-01
    }

    // ── Internos ──────────────────────────────────────────────────────────
    private Usuario crear(String nombre, String correo, String contrasena, String rol, String estado) {
        validarNombre(nombre);
        validarCorreo(correo);
        validarClave(contrasena);
        validarRol(rol);
        validarEstado(estado);

        String c = normalizar(correo);
        if (repo.findByCorreo(c).isPresent()) {                       // RN-02
            throw new ConflictoException("El correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(nombre.trim());
        u.setCorreo(c);
        u.setContrasenaHash(encoder.encode(contrasena));              // RNF-01
        u.setRol(rol);
        u.setEstado(estado);
        return repo.save(u);
    }

    private void protegerAdmin(int idObjetivo, String nuevoRol, String nuevoEstado, Usuario admin) {
        if (admin.getIdUsuario() == idObjetivo) {
            if (!"administrador".equals(nuevoRol)) {
                throw new NegocioException("No puedes quitarte a ti mismo el rol de administrador");
            }
            if (!"activo".equals(nuevoEstado)) {
                throw new NegocioException("No puedes suspender tu propia cuenta");
            }
        }
    }

    private static void validarNombre(String n) {
        if (vacio(n)) throw new NegocioException("El nombre es obligatorio");
        if (n.trim().length() > 100) throw new NegocioException("El nombre no puede superar 100 caracteres");
    }
    private static void validarCorreo(String c) {
        if (vacio(c)) throw new NegocioException("El correo es obligatorio");
        // misma idea que el CHECK de la tabla: algo@algo.algo
        if (c.trim().length() > 150 || !c.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new NegocioException("El correo no tiene un formato válido");
        }
    }
    private static void validarClave(String p) {
        if (p == null || p.length() < CLAVE_MINIMA) {
            throw new NegocioException("La contraseña debe tener al menos " + CLAVE_MINIMA + " caracteres");
        }
    }
    private static void validarRol(String rol) {
        if (!ROLES.contains(rol)) throw new NegocioException("Rol inválido: use cliente, dueño o administrador");
    }
    private static void validarEstado(String e) {
        if (!ESTADOS.contains(e)) throw new NegocioException("Estado inválido: use activo o suspendido");
    }
    private static boolean vacio(String s) { return s == null || s.trim().isEmpty(); }
    private static String normalizar(String correo) { return correo.trim().toLowerCase(); }
}