package com.app.sabrosometro.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.model.UsuarioDto;
import com.app.sabrosometro.model.UsuarioEdicionRequest;
import com.app.sabrosometro.model.UsuarioNuevoRequest;
import com.app.sabrosometro.service.FotoUsuarioService;
import com.app.sabrosometro.service.NegocioException;
import com.app.sabrosometro.service.PermisoException;
import com.app.sabrosometro.service.SesionService;
import com.app.sabrosometro.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Gestión de cuentas (actor Administrador). El interceptor deja pasar a cualquier usuario
 * con sesión solo en GET /usuarios/{id}, y aquí se exige que sea SU propio perfil.
 *   GET    /usuarios                   → lista                    200   (admin)
 *   GET    /usuarios/{id}              → uno                      200 · 403 · 404
 *   GET    /usuarios/rol/{rol}         → por rol                  200   (admin)
 *   POST   /usuarios       + JSON      → crea (cualquier rol)     201   (admin)
 *   PUT    /usuarios/{id}  + JSON      → edita datos/rol/estado   200 · 404
 *   PUT    /usuarios/{id}/estado       → suspende o reactiva      200 · 404
 *   PUT    /usuarios/{id}/contrasena   → cambia mi contraseña     204 · 400 · 403
 *   DELETE /usuarios/{id}              → elimina                  204 · 404 · 409
 */
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    record EstadoRequest(String estado) { }

    record ContrasenaRequest(String actual, String nueva) { }

    private final UsuarioService service;
    private final SesionService sesion;
    private final FotoUsuarioService fotos;

    public UsuarioController(UsuarioService service, SesionService sesion, FotoUsuarioService fotos) {
        this.service = service;
        this.sesion = sesion;
        this.fotos = fotos;
    }

    @GetMapping
    public List<UsuarioDto> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioDto> buscar(@PathVariable("id") int id, HttpServletRequest http) {
        Usuario actual = sesion.requerir(http);
        if (!"administrador".equals(actual.getRol()) && actual.getIdUsuario() != id) {
            throw new PermisoException("No puedes ver el perfil de otra persona");
        }
        return service.obtener(id).map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/rol/{rol}")
    public List<UsuarioDto> porRol(@PathVariable("rol") String rol) {
        return service.listarPorRol(rol);
    }

    @PostMapping
    public ResponseEntity<UsuarioDto> crear(@RequestBody UsuarioNuevoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearComoAdmin(req));
    }

    @PostMapping("/{id}/foto")
    public ResponseEntity<Void> subirFoto(@PathVariable("id") int id,
                                        @RequestParam("foto") MultipartFile foto,
                                        HttpServletRequest http) {
        Usuario actual = sesion.requerir(http);
        if (actual.getIdUsuario() != id) {
            throw new PermisoException("Solo puedes cambiar tu propia foto");
        }
        fotos.guardar(id, foto);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioDto> actualizar(@PathVariable("id") int id,
                                                 @RequestBody UsuarioEdicionRequest req,
                                                 HttpServletRequest http) {
        return service.editar(id, req, sesion.requerir(http))
                      .map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<UsuarioDto> cambiarEstado(@PathVariable("id") int id,
                                                    @RequestBody EstadoRequest req,
                                                    HttpServletRequest http) {
        return service.cambiarEstado(id, req.estado(), sesion.requerir(http))
                      .map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/contrasena")
    public ResponseEntity<Void> cambiarContrasena(@PathVariable("id") int id,
                                                @RequestBody ContrasenaRequest req,
                                                HttpServletRequest http) {
        Usuario actual = sesion.requerir(http);
        if (actual.getIdUsuario() != id) {
            throw new PermisoException("Solo puedes cambiar tu propia contraseña");
        }
        if (req == null) throw new NegocioException("Faltan los datos");
        service.cambiarContrasena(id, req.actual(), req.nueva());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") int id, HttpServletRequest http) {
        return service.eliminar(id, sesion.requerir(http))
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}