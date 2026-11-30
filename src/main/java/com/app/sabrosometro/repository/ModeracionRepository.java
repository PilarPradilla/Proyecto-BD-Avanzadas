package com.app.sabrosometro.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.ComentarioModeracion;

/** SQL de la moderación de comentarios (OE-5, RF-09). */
@Repository
public class ModeracionRepository {

    private static final int LIMITE = 200;

    private static final RowMapper<ComentarioModeracion> MAPPER = (rs, n) -> new ComentarioModeracion(
            rs.getInt("id_comentario"), rs.getInt("id_usuario"), rs.getString("nombre_usuario"),
            rs.getString("estado_usuario"), rs.getInt("id_restaurante"), rs.getString("nombre_restaurante"),
            rs.getString("texto"), rs.getObject("fecha", LocalDateTime.class), rs.getBoolean("visible"));

    private final JdbcTemplate jdbc;

    public ModeracionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Filtros opcionales (null = sin filtro). Los más recientes primero, máximo 200. */
    public List<ComentarioModeracion> listar(Boolean visible, Integer idRestaurante) {
        StringBuilder sql = new StringBuilder("""
                SELECT c.id_comentario, c.id_usuario, u.nombre AS nombre_usuario, u.estado AS estado_usuario,
                       c.id_restaurante, r.nombre AS nombre_restaurante, c.texto, c.fecha, c.visible
                  FROM comentario c
                  JOIN usuario u     ON u.id_usuario = c.id_usuario
                  JOIN restaurante r ON r.id_restaurante = c.id_restaurante
                 WHERE 1 = 1
                """);
        List<Object> args = new ArrayList<>();
        if (visible != null) {
            sql.append(" AND c.visible = ?");
            args.add(visible);
        }
        if (idRestaurante != null) {
            sql.append(" AND c.id_restaurante = ?");
            args.add(idRestaurante);
        }
        sql.append(" ORDER BY c.fecha DESC, c.id_comentario DESC LIMIT ").append(LIMITE);
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    /** @return filas afectadas (0 si el comentario no existe). */
    public int cambiarVisible(int idComentario, boolean visible) {
        return jdbc.update("UPDATE comentario SET visible = ? WHERE id_comentario = ?",
                visible, idComentario);
    }
}
