package com.app.sabrosometro.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.app.sabrosometro.service.ConflictoException;
import com.app.sabrosometro.service.NegocioException;
import com.app.sabrosometro.service.NoAutenticadoException;
import com.app.sabrosometro.service.PermisoException;

import java.sql.SQLException;
import java.util.Map;

/**
 * Convierte errores en respuestas HTTP claras con el formato {"error": "..."},
 * que es el que lee el front (textoError en restaurante.html, login.html, etc.).
 */
@RestControllerAdvice
public class ManejadorErrores {

    // ── Excepciones de la capa de servicio ────────────────────────────
    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Map<String, String>> negocio(NegocioException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<Map<String, String>> conflicto(ConflictoException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NoAutenticadoException.class)
    public ResponseEntity<Map<String, String>> noAutenticado(NoAutenticadoException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PermisoException.class)
    public ResponseEntity<Map<String, String>> sinPermiso(PermisoException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
    }

    /** Cuerpo que no es JSON válido, o un campo con tipo incorrecto (por ejemplo "precio": "abc") → 400. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error",
                "El cuerpo de la petición no es un JSON válido o tiene un campo con tipo incorrecto"));
    }

    /** Archivo por encima de spring.servlet.multipart.max-file-size → 400 con el formato {"error": ...}. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> archivoGrande(MaxUploadSizeExceededException e) {
        String causa = e.getMostSpecificCause().getMessage();
        System.err.println("[multipart] rechazado por tamaño: " + causa);   // para ver el motivo real en la consola
        return ResponseEntity.badRequest().body(Map.of("error",
                "El servidor rechazó el archivo por tamaño (máx. 5 MB por imagen). Detalle: " + causa));
    }

    // ── Errores de PostgreSQL ─────────────────────────────────────────
    /** Violó una restricción: FK, CHECK, UNIQUE o NOT NULL → 409 Conflict. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", mensajeDePostgres(e)));
    }

    /**
     * RAISE EXCEPTION de un procedimiento o trigger (SQLSTATE P0001) → 400 Bad Request.
     * Cualquier otro error de base de datos → 500, y el detalle queda en la consola.
     */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> baseDeDatos(DataAccessException e) {
        if (e.getMostSpecificCause() instanceof SQLException sql
                && "P0001".equals(sql.getSQLState())) {
            return ResponseEntity.badRequest().body(Map.of("error", mensajeDePostgres(e)));
        }
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Error de base de datos: revisen la consola"));
    }

    /** Primera línea del mensaje de PostgreSQL, sin el prefijo "ERROR: ". */
    private static String mensajeDePostgres(DataAccessException e) {
        String m = e.getMostSpecificCause().getMessage();
        return m.split("\n")[0].replace("ERROR: ", "");
    }
}