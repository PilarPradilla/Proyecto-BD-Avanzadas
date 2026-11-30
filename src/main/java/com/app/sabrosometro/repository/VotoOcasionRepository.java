package com.app.sabrosometro.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.ConteoOcasion;
import com.app.sabrosometro.model.RestaurantePorOcasion;
import com.app.sabrosometro.model.VotoOcasion;

/** Votos de ocasión (tabla intermedia usuario – restaurante – ocasión). Aquí vive TODO el SQL. */
@Repository
public class VotoOcasionRepository {

    private final JdbcTemplate jdbc;

    public VotoOcasionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<VotoOcasion> MAPPER = (rs, n) -> {
        VotoOcasion v = new VotoOcasion();
        v.setIdUsuario(rs.getInt("id_usuario"));
        v.setIdRestaurante(rs.getInt("id_restaurante"));
        v.setIdOcasion(rs.getInt("id_ocasion"));
        v.setFecha(rs.getObject("fecha", LocalDateTime.class));
        return v;
    };

    /** Ocasiones que un usuario ya votó en un restaurante (para marcarlas en la pantalla). */
    public List<VotoOcasion> findByUsuarioYRestaurante(int idUsuario, int idRestaurante) {
        return jdbc.query("""
                SELECT id_usuario, id_restaurante, id_ocasion, fecha
                  FROM voto_ocasion
                 WHERE id_usuario = ? AND id_restaurante = ?
                 ORDER BY id_ocasion
                """, MAPPER, idUsuario, idRestaurante);
    }

    /**
     * INSERT del voto. Si el usuario ya votó esa ocasión para ese restaurante, la llave primaria
     * compuesta lanza DuplicateKeyException; si el usuario está suspendido, el trigger RN-14.
     */
    public VotoOcasion insert(VotoOcasion v) {
        LocalDateTime fecha = jdbc.queryForObject("""
                INSERT INTO voto_ocasion (id_usuario, id_restaurante, id_ocasion)
                VALUES (?, ?, ?)
                RETURNING fecha
                """, (rs, n) -> rs.getObject("fecha", LocalDateTime.class),
                v.getIdUsuario(), v.getIdRestaurante(), v.getIdOcasion());
        v.setFecha(fecha);
        return v;
    }

    /** true si borró el voto; false si no existía. */
    public boolean delete(int idUsuario, int idRestaurante, int idOcasion) {
        return jdbc.update("""
                DELETE FROM voto_ocasion
                 WHERE id_usuario = ? AND id_restaurante = ? AND id_ocasion = ?
                """, idUsuario, idRestaurante, idOcasion) > 0;
    }

    /** Votos por ocasión de un restaurante; las ocasiones sin votos salen con 0 (LEFT JOIN). */
    public List<ConteoOcasion> conteoPorRestaurante(int idRestaurante) {
        return jdbc.query("""
                SELECT o.id_ocasion, o.nombre, COUNT(v.id_usuario) AS votos
                  FROM ocasion o
                  LEFT JOIN voto_ocasion v
                         ON v.id_ocasion = o.id_ocasion AND v.id_restaurante = ?
                 GROUP BY o.id_ocasion, o.nombre
                 ORDER BY votos DESC, o.nombre
                """,
                (rs, n) -> new ConteoOcasion(rs.getInt("id_ocasion"), rs.getString("nombre"),
                                             rs.getInt("votos")),
                idRestaurante);
    }

    /** Ranking de restaurantes para una ocasión: más votos primero, luego mejor promedio. */
    public List<RestaurantePorOcasion> restaurantesPorOcasion(int idOcasion) {
        return jdbc.query("""
                SELECT r.id_restaurante, r.nombre, r.tipo_comida, r.zona, r.promedio_general,
                       COUNT(*) AS votos
                  FROM voto_ocasion v
                  JOIN restaurante r ON r.id_restaurante = v.id_restaurante
                 WHERE v.id_ocasion = ?
                 GROUP BY r.id_restaurante, r.nombre, r.tipo_comida, r.zona, r.promedio_general
                 ORDER BY votos DESC, r.promedio_general DESC, r.nombre
                """,
                (rs, n) -> new RestaurantePorOcasion(
                        rs.getInt("id_restaurante"), rs.getString("nombre"),
                        rs.getString("tipo_comida"), rs.getString("zona"),
                        rs.getBigDecimal("promedio_general"), rs.getInt("votos")),
                idOcasion);
    }
}
