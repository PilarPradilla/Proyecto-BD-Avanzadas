package com.app.sabrosometro.repository;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.ComparacionRestaurante;
import com.app.sabrosometro.model.ConteoOcasion;
import com.app.sabrosometro.model.PlatoDestacado;

/**
 * Comparación de varios restaurantes en TRES consultas (sin importar cuántos se comparen):
 * datos y promedios, ocasiones más votadas y plato mejor calificado. Se evita una consulta por
 * restaurante (problema N+1) y todos los ids van como parámetro.
 */
@Repository
public class ComparacionRepository {

    private static final int TOP_OCASIONES = 3;

    private final NamedParameterJdbcTemplate jdbc;

    public ComparacionRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Devuelve solo los que existen; el orden NO está garantizado (lo ordena el servicio). */
    public List<ComparacionRestaurante> comparar(List<Integer> ids) {
        MapSqlParameterSource p = new MapSqlParameterSource("ids", ids).addValue("top", TOP_OCASIONES);

        Map<Integer, List<ConteoOcasion>> ocasiones = new HashMap<>();
        jdbc.query("""
                SELECT id_restaurante, id_ocasion, nombre, votos FROM (
                    SELECT v.id_restaurante, o.id_ocasion, o.nombre, COUNT(*) AS votos,
                           ROW_NUMBER() OVER (PARTITION BY v.id_restaurante
                                              ORDER BY COUNT(*) DESC, o.nombre) AS pos
                      FROM voto_ocasion v
                      JOIN ocasion o ON o.id_ocasion = v.id_ocasion
                     WHERE v.id_restaurante IN (:ids)
                     GROUP BY v.id_restaurante, o.id_ocasion, o.nombre) x
                 WHERE pos <= :top
                 ORDER BY id_restaurante, pos
                """, p, rs -> {
            ocasiones.computeIfAbsent(rs.getInt("id_restaurante"), k -> new ArrayList<>())
                     .add(new ConteoOcasion(rs.getInt("id_ocasion"), rs.getString("nombre"), rs.getInt("votos")));
        });

        Map<Integer, PlatoDestacado> destacados = new HashMap<>();
        jdbc.query("""
                SELECT DISTINCT ON (id_restaurante) id_restaurante, nombre, promedio, total FROM (
                    SELECT p.id_restaurante, p.nombre,
                           ROUND(AVG(cp.puntuacion), 1)         AS promedio,
                           COUNT(cp.id_calificacion_plato)      AS total
                      FROM plato p
                      JOIN calificacion_plato cp ON cp.id_plato = p.id_plato
                     WHERE p.id_restaurante IN (:ids)
                     GROUP BY p.id_plato, p.id_restaurante, p.nombre) x
                 ORDER BY id_restaurante, promedio DESC, total DESC, nombre
                """, p, rs -> {
            destacados.put(rs.getInt("id_restaurante"),
                    new PlatoDestacado(rs.getString("nombre"), rs.getBigDecimal("promedio"), rs.getInt("total")));
        });

        return jdbc.query("""
                SELECT r.id_restaurante, r.nombre, r.tipo_comida, r.zona, r.direccion,
                       r.hora_apertura, r.hora_cierre, r.promedio_general, r.total_calificaciones,
                       cr.sabor, cr.atencion, cr.ambiente, cr.limpieza,
                       pl.precio_promedio, pl.precio_min, pl.precio_max, COALESCE(pl.total_platos, 0) AS total_platos
                  FROM restaurante r
                  LEFT JOIN LATERAL (
                       SELECT ROUND(AVG(c.sabor), 2)            AS sabor,
                              ROUND(AVG(c.atencion_cliente), 2) AS atencion,
                              ROUND(AVG(c.ambiente), 2)         AS ambiente,
                              ROUND(AVG(c.limpieza), 2)         AS limpieza
                         FROM calificacion_restaurante c
                        WHERE c.id_restaurante = r.id_restaurante) cr ON true
                  LEFT JOIN LATERAL (
                       SELECT ROUND(AVG(x.precio), 2) AS precio_promedio,
                              MIN(x.precio) AS precio_min, MAX(x.precio) AS precio_max,
                              COUNT(*) AS total_platos
                         FROM plato x WHERE x.id_restaurante = r.id_restaurante) pl ON true
                 WHERE r.id_restaurante IN (:ids)
                """, p, (rs, n) -> {
            int id = rs.getInt("id_restaurante");
            return new ComparacionRestaurante(
                    id, rs.getString("nombre"), rs.getString("tipo_comida"), rs.getString("zona"),
                    rs.getString("direccion"),
                    rs.getObject("hora_apertura", LocalTime.class), rs.getObject("hora_cierre", LocalTime.class),
                    rs.getBigDecimal("promedio_general"), rs.getInt("total_calificaciones"),
                    rs.getBigDecimal("sabor"), rs.getBigDecimal("atencion"),
                    rs.getBigDecimal("ambiente"), rs.getBigDecimal("limpieza"),
                    rs.getBigDecimal("precio_promedio"), rs.getBigDecimal("precio_min"),
                    rs.getBigDecimal("precio_max"), rs.getInt("total_platos"),
                    ocasiones.getOrDefault(id, List.of()), destacados.get(id));
        });
    }
}
