package com.app.sabrosometro.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.HistorialPrecioVista;
import com.app.sabrosometro.model.RestauranteDueno;

/** Consultas del panel del dueño: sus restaurantes y el historial de precios de uno de ellos. */
@Repository
public class DuenoRepository {

    private static final int LIMITE_HISTORIAL = 200;

    private final JdbcTemplate jdbc;

    public DuenoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Un dueño puede tener varios restaurantes (restaurante.id_dueno no es único). */
    public List<RestauranteDueno> findRestaurantes(int idDueno) {
        return jdbc.query("""
                SELECT r.id_restaurante, r.nombre, r.tipo_comida, r.zona,
                       r.promedio_general, r.total_calificaciones,
                       (SELECT COUNT(*) FROM plato p WHERE p.id_restaurante = r.id_restaurante) AS total_platos,
                       (SELECT ROUND(AVG(p.precio), 2) FROM plato p
                         WHERE p.id_restaurante = r.id_restaurante)                              AS precio_promedio
                  FROM restaurante r
                 WHERE r.id_dueno = ?
                 ORDER BY r.nombre
                """,
                (rs, n) -> new RestauranteDueno(
                        rs.getInt("id_restaurante"), rs.getString("nombre"), rs.getString("tipo_comida"),
                        rs.getString("zona"), rs.getBigDecimal("promedio_general"),
                        rs.getInt("total_calificaciones"), rs.getInt("total_platos"),
                        rs.getBigDecimal("precio_promedio")),
                idDueno);
    }

    /** Cambios de precio de TODOS los platos del restaurante, del más reciente al más antiguo. */
    public List<HistorialPrecioVista> findHistorial(int idRestaurante) {
        return jdbc.query("""
                SELECT h.id_historial, h.id_plato, p.nombre AS nombre_plato, u.nombre AS nombre_usuario,
                       h.precio_anterior, h.precio_nuevo, h.fecha
                  FROM historial_precio_plato h
                  JOIN plato p   ON p.id_plato = h.id_plato
                  JOIN usuario u ON u.id_usuario = h.id_usuario
                 WHERE p.id_restaurante = ?
                 ORDER BY h.fecha DESC, h.id_historial DESC
                 LIMIT\s""" + LIMITE_HISTORIAL,
                (rs, n) -> new HistorialPrecioVista(
                        rs.getInt("id_historial"), rs.getInt("id_plato"), rs.getString("nombre_plato"),
                        rs.getString("nombre_usuario"), rs.getBigDecimal("precio_anterior"),
                        rs.getBigDecimal("precio_nuevo"), rs.getObject("fecha", LocalDateTime.class)),
                idRestaurante);
    }
}
