package com.app.sabrosometro.repository;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.FiltroRestaurantes;
import com.app.sabrosometro.model.RestauranteResumen;

/**
 * Búsqueda y filtros (RF-03, RF-04, RF-05) en una sola consulta.
 *
 * Diseño pensado para RNF-04 (< 1 s):
 *  - Los filtros sobre columnas de restaurante (nombre, tipo, zona, ocasión) van DENTRO,
 *    así usan los índices idx_restaurante_*.
 *  - Los promedios por criterio y el precio se calculan con LATERAL: solo para los
 *    restaurantes que pasaron esos filtros, no para toda la tabla.
 *  - Los filtros sobre promedios y precio van FUERA, porque dependen de lo calculado.
 * Todos los valores van como parámetros (nunca concatenados). Lo único que se concatena
 * son nombres de columna y de orden elegidos de listas blancas fijas.
 */
@Repository
public class BusquedaRestauranteRepository {

    /** Criterio del front → columna de la consulta externa (lista blanca). */
    private static final Map<String, String> COLUMNA_CRITERIO = Map.of(
            "general",   "t.promedio_general",
            "sabor",     "t.sabor",
            "atencion",  "t.atencion",
            "ambiente",  "t.ambiente",
            "limpieza",  "t.limpieza");

    private static final Map<String, String> ORDEN = Map.of(
            "nombre",       "t.nombre ASC",
            "calificacion", "t.promedio_general DESC, t.total_calificaciones DESC, t.nombre ASC",
            "precio_asc",   "t.precio_promedio ASC NULLS LAST, t.nombre ASC",
            "precio_desc",  "t.precio_promedio DESC NULLS LAST, t.nombre ASC");

    private static final RowMapper<RestauranteResumen> MAPPER = (rs, n) -> new RestauranteResumen(
            rs.getInt("id_restaurante"),
            rs.getString("nombre"),
            rs.getString("tipo_comida"),
            rs.getString("direccion"),
            rs.getString("zona"),
            rs.getBigDecimal("promedio_general"),
            rs.getInt("total_calificaciones"),
            rs.getBigDecimal("precio_promedio"),
            rs.getBigDecimal("sabor"),
            rs.getBigDecimal("atencion"),
            rs.getBigDecimal("ambiente"),
            rs.getBigDecimal("limpieza"));

    private final NamedParameterJdbcTemplate jdbc;

    public BusquedaRestauranteRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RestauranteResumen> buscar(FiltroRestaurantes f) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        StringBuilder interno = new StringBuilder();   // filtros sobre restaurante
        StringBuilder externo = new StringBuilder();   // filtros sobre promedios y precio

        if (hay(f.texto())) {
            p.addValue("q", "%" + f.texto().toLowerCase().replace("!", "!!")
                                           .replace("%", "!%").replace("_", "!_") + "%");
            interno.append("""
                 AND (LOWER(r.nombre) LIKE :q ESCAPE '!'
                   OR LOWER(r.tipo_comida) LIKE :q ESCAPE '!'
                   OR LOWER(r.zona) LIKE :q ESCAPE '!'
                   OR EXISTS (SELECT 1 FROM voto_ocasion v
                                JOIN ocasion o ON o.id_ocasion = v.id_ocasion
                               WHERE v.id_restaurante = r.id_restaurante
                                 AND LOWER(o.nombre) LIKE :q ESCAPE '!'))
                """);
        }
        if (hay(f.tipos())) {
            p.addValue("tipos", f.tipos());
            interno.append(" AND r.tipo_comida IN (:tipos)\n");
        }
        if (hay(f.zonas())) {
            p.addValue("zonas", f.zonas());
            interno.append(" AND r.zona IN (:zonas)\n");
        }
        if (hay(f.ocasiones())) {
            p.addValue("ocasiones", f.ocasiones());
            interno.append("""
                 AND EXISTS (SELECT 1 FROM voto_ocasion v
                              WHERE v.id_restaurante = r.id_restaurante
                                AND v.id_ocasion IN (:ocasiones))
                """);
        }
        if (f.minCalif() != null && f.minCalif().signum() > 0) {
            p.addValue("minCalif", f.minCalif());
            externo.append(" AND COALESCE(").append(COLUMNA_CRITERIO.get(f.criterio()))
                   .append(", 0) >= :minCalif\n");
        }
        if (f.precioMin() != null) {
            p.addValue("precioMin", f.precioMin());
            externo.append(" AND t.precio_promedio >= :precioMin\n");
        }
        if (f.precioMax() != null) {
            p.addValue("precioMax", f.precioMax());
            externo.append(" AND t.precio_promedio <= :precioMax\n");
        }

        String sql = """
                SELECT t.* FROM (
                  SELECT r.id_restaurante, r.nombre, r.tipo_comida, r.direccion, r.zona,
                         r.promedio_general, r.total_calificaciones,
                         pl.precio_promedio, cr.sabor, cr.atencion, cr.ambiente, cr.limpieza
                    FROM restaurante r
                    LEFT JOIN LATERAL (
                         SELECT ROUND(AVG(x.precio), 2) AS precio_promedio
                           FROM plato x WHERE x.id_restaurante = r.id_restaurante) pl ON true
                    LEFT JOIN LATERAL (
                         SELECT ROUND(AVG(c.sabor), 2)            AS sabor,
                                ROUND(AVG(c.atencion_cliente), 2) AS atencion,
                                ROUND(AVG(c.ambiente), 2)         AS ambiente,
                                ROUND(AVG(c.limpieza), 2)         AS limpieza
                           FROM calificacion_restaurante c
                          WHERE c.id_restaurante = r.id_restaurante) cr ON true
                   WHERE 1 = 1
                """ + interno + """
                ) t
                WHERE 1 = 1
                """ + externo + " ORDER BY " + ORDEN.get(f.orden());

        return jdbc.query(sql, p, MAPPER);
    }

    private static boolean hay(String s)       { return s != null && !s.isBlank(); }
    private static boolean hay(List<?> lista)  { return lista != null && !lista.isEmpty(); }
}