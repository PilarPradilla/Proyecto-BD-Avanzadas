package com.app.sabrosometro.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.sabrosometro.model.LoginRequest;
import com.app.sabrosometro.model.RegistroRequest;
import com.app.sabrosometro.model.Usuario;
import com.app.sabrosometro.model.UsuarioDto;
import com.app.sabrosometro.service.SesionService;
import com.app.sabrosometro.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;

/**
 *   POST /auth/registro + JSON → crea un cliente              201 · 400 · 409   (RF-01)
 *   POST /auth/login    + JSON → abre sesión                  200 · 401 · 403   (RF-02)
 *   POST /auth/logout          → cierra sesión                204
 *   GET  /auth/me  (alias /auth/yo) → usuario de la sesión   200 · 401
 * Los errores salen como {"error": "..."} desde ManejadorErrores.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService usuarios;
    private final SesionService sesion;

    public AuthController(UsuarioService usuarios, SesionService sesion) {
        this.usuarios = usuarios;
        this.sesion = sesion;
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioDto> registro(@RequestBody RegistroRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarios.registrar(req));
    }

    @PostMapping("/login")
    public UsuarioDto login(@RequestBody LoginRequest req, HttpServletRequest http) {
        Usuario u = usuarios.autenticar(req);
        sesion.iniciar(http, u);
        return UsuarioDto.de(u);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest http) {
        sesion.cerrar(http);
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/me", "/yo"})
    public UsuarioDto yo(HttpServletRequest http) {
        return UsuarioDto.de(sesion.requerir(http));
    }
}