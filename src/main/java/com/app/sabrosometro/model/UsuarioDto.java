package com.app.sabrosometro.model;

import java.time.LocalDate;

/**
 * Lo único que la API expone de un usuario.
 * Nunca incluye contrasena_hash (RNF-01): el modelo Usuario no debe salir por JSON.
 */
public record UsuarioDto(int idUsuario, String nombre, String correo,
                         String rol, String estado, LocalDate fechaRegistro) {

    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getIdUsuario(), u.getNombre(), u.getCorreo(),
                              u.getRol(), u.getEstado(), u.getFechaRegistro());
    }
}