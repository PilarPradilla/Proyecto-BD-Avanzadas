package com.app.sabrosometro.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.ComentarioVista;
import com.app.sabrosometro.model.MiCalificacion;
import com.app.sabrosometro.model.PlatoResumen;
import com.app.sabrosometro.model.ResenaRequest;

/**
 * Todo el SQL de las reseñas. Llama a los procedimientos almacenados
 *   pr_registrar_resena                    (RF-07)
 *   pr_modificar_calificacion_restaurante  (RF-18)
 * y ofrece las consultas que necesita la página del restaurante (comentarios, mi calificación,
 * notas de los platos). Los CAST hacen que PostgreSQL encuentre el procedimiento aunque JDBC mande
 * el parámetro como entero o como NULL sin tipo.
 */
@Repository
public class ResenaRepository {

    private final JdbcTemplate jdbc;

    public ResenaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ── RF-07 y RF-18: procedimientos ──────────────────────────────────

    /** RF-07: inserta la calificación y, si viene, el comentario. */
    public void registrar(ResenaRequest r) {
        jdbc.update("""
                CALL pr_registrar_resena(
                    CAST(? AS INT), CAST(? AS INT),
                    CAST(? AS SMALLINT), CAST(? AS SMALLINT),
                    CAST(? AS SMALLINT), CAST(? AS SMALLINT),
                    CAST(? AS TEXT))
                """,
                r.idUsuario(), r.idRestaurante(),
                r.sabor(), r.atencionCliente(), r.ambiente(), r.limpieza(),
                r.comentario());
    }

    /** RF-18: modifica la calificación que el usuario ya hizo a ese restaurante. */
    public void modificar(ResenaRequest r) {
        jdbc.update("""
                CALL pr_modificar_calificacion_restaurante(
                    CAST(? AS INT), CAST(? AS INT),
                    CAST(? AS SMALLINT), CAST(? AS SMALLINT),
                    CAST(? AS SMALLINT), CAST(? AS SMALLINT))
                """,
                r.idUsuario(), r.idRestaurante(),
                r.sabor(), r.atencionCliente(), r.ambiente(), r.limpieza());
    }

    // ── Calificación del restaurante ───────────────────────────────────

    public Optional<MiCalificacion> findMiCalificacion(int idUsuario, int idRestaurante) {
        return jdbc.query("""
                SELECT sabor, atencion_cliente, ambiente, limpieza, fecha
                  FROM calificacion_restaurante
                 WHERE id_usuario = ? AND id_restaurante = ?
                """,
                (rs, n) -> new MiCalificacion(rs.getInt("sabor"), rs.getInt("atencion_cliente"),
                        rs.getInt("ambiente"), rs.getInt("limpieza"),
                        rs.getObject("fecha", LocalDate.class)),
                idUsuario, idRestaurante).stream().findFirst();
    }

    // ── Comentarios ────────────────────────────────────────────────────

    private static final RowMapper<ComentarioVista> COMENTARIO = (rs, n) -> new ComentarioVista(
            rs.getInt("id_comentario"), rs.getInt("id_usuario"), rs.getString("nombre_usuario"),
            rs.getString("texto"), rs.getObject("fecha", LocalDateTime.class));

    /** Solo los visibles (los ocultados por el administrador no se muestran), del más nuevo al más viejo. */
    public List<ComentarioVista> findComentarios(int idRestaurante) {
        return jdbc.query("""
                SELECT c.id_comentario, c.id_usuario, u.nombre AS nombre_usuario, c.texto, c.fecha
                  FROM comentario c
                  JOIN usuario u ON u.id_usuario = c.id_usuario
                 WHERE c.id_restaurante = ? AND c.visible = true
                 ORDER BY c.fecha DESC, c.id_comentario DESC
                """, COMENTARIO, idRestaurante);
    }

    /** INSERT + lectura en una sola sentencia (CTE); si el usuario está suspendido, el trigger RN-14 la rechaza. */
    public ComentarioVista insertComentario(int idUsuario, int idRestaurante, String texto) {
        return jdbc.queryForObject("""
                WITH nuevo AS (
                    INSERT INTO comentario (id_usuario, id_restaurante, texto)
                    VALUES (?, ?, ?)
                    RETURNING id_comentario, id_usuario, texto, fecha)
                SELECT n.id_comentario, n.id_usuario, u.nombre AS nombre_usuario, n.texto, n.fecha
                  FROM nuevo n
                  JOIN usuario u ON u.id_usuario = n.id_usuario
                """, COMENTARIO, idUsuario, idRestaurante, texto);
    }

    // ── Calificación de platos ─────────────────────────────────────────

    /**
     * Crea o cambia MI nota de un plato en una sola sentencia atómica (UNIQUE usuario+plato = una nota por plato).
     * El trigger RN-14 también corre aquí: un usuario suspendido no puede calificar.
     */
    public void upsertCalificacionPlato(int idUsuario, int idPlato, int puntuacion, String comentario) {
        jdbc.update("""
                INSERT INTO calificacion_plato (id_usuario, id_plato, puntuacion, comentario)
                VALUES (CAST(? AS INT), CAST(? AS INT), CAST(? AS SMALLINT), CAST(? AS TEXT))
                ON CONFLICT (id_usuario, id_plato) DO UPDATE
                   SET puntuacion = EXCLUDED.puntuacion,
                       comentario = COALESCE(EXCLUDED.comentario, calificacion_plato.comentario),
                       fecha      = CURRENT_DATE
                """, idUsuario, idPlato, puntuacion, comentario);
    }

    /** Promedio, total y mi nota de cada plato de un restaurante (los platos sin notas salen con 0). */
    public List<PlatoResumen> findResumenPlatos(int idUsuario, int idRestaurante) {
        return jdbc.query("""
                SELECT p.id_plato,
                       COALESCE(ROUND(AVG(cp.puntuacion), 1), 0)                 AS promedio,
                       COUNT(cp.id_calificacion_plato)                           AS total,
                       MAX(CASE WHEN cp.id_usuario = ? THEN cp.puntuacion END)   AS mi_puntuacion
                  FROM plato p
                  LEFT JOIN calificacion_plato cp ON cp.id_plato = p.id_plato
                 WHERE p.id_restaurante = ?
                 GROUP BY p.id_plato
                 ORDER BY p.id_plato
                """,
                (rs, n) -> {
                    int mia = rs.getInt("mi_puntuacion");
                    Integer miPuntuacion = rs.wasNull() ? null : mia;
                    return new PlatoResumen(rs.getInt("id_plato"), rs.getDouble("promedio"),
                            rs.getInt("total"), miPuntuacion);
                },
                idUsuario, idRestaurante);
    }
}
