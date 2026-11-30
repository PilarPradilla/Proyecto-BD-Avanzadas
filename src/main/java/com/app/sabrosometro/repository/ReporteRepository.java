package com.app.sabrosometro.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.app.sabrosometro.model.FavoritosPorRestaurante;
import com.app.sabrosometro.model.PlatoCaro;
import com.app.sabrosometro.model.PlatoSobrePromedio;
import com.app.sabrosometro.model.UsuarioActivo;

/** Preguntas de negocio P5, P8, P9 y P10: solo lectura, una consulta SQL por pregunta. */
@Repository
public class ReporteRepository {

    private final JdbcTemplate jdbc;

    public ReporteRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * P5: usuarios que tienen cada restaurante en su lista, de mayor a menor.
     * LEFT JOIN para que también aparezcan los restaurantes que nadie ha guardado (0).
     * Por RN-11 un usuario aparece una sola vez por restaurante, así que COUNT(*) = usuarios distintos.
     * "usuarios" cuenta ambas listas (favorito y por_visitar); para contar solo "favorito" se ordena
     * por "enFavoritos" en lugar de "usuarios".
     */
    public List<FavoritosPorRestaurante> favoritosPorRestaurante() {
        return jdbc.query("""
                SELECT r.id_restaurante, r.nombre,
                       COUNT(f.id_favorito)                                        AS usuarios,
                       COUNT(f.id_favorito) FILTER (WHERE f.tipo_lista = 'favorito')    AS en_favoritos,
                       COUNT(f.id_favorito) FILTER (WHERE f.tipo_lista = 'por_visitar') AS por_visitar
                  FROM restaurante r
                  LEFT JOIN favorito f ON f.id_restaurante = r.id_restaurante
                 GROUP BY r.id_restaurante, r.nombre
                 ORDER BY usuarios DESC, r.nombre
                """,
                (rs, n) -> new FavoritosPorRestaurante(rs.getInt("id_restaurante"), rs.getString("nombre"),
                        rs.getInt("usuarios"), rs.getInt("en_favoritos"), rs.getInt("por_visitar")));
    }

    /**
     * P5 para UN restaurante: cuántas personas lo tienen en cada lista. Devuelve vacío si el restaurante no existe.
     * El ícono de favoritos usa "enFavoritos" (solo la lista 'favorito', no 'por_visitar').
     */
    public java.util.Optional<FavoritosPorRestaurante> favoritosDeRestaurante(int idRestaurante) {
        return jdbc.query("""
                SELECT r.id_restaurante, r.nombre,
                       COUNT(f.id_favorito)                                        AS usuarios,
                       COUNT(f.id_favorito) FILTER (WHERE f.tipo_lista = 'favorito')    AS en_favoritos,
                       COUNT(f.id_favorito) FILTER (WHERE f.tipo_lista = 'por_visitar') AS por_visitar
                  FROM restaurante r
                  LEFT JOIN favorito f ON f.id_restaurante = r.id_restaurante
                 WHERE r.id_restaurante = ?
                 GROUP BY r.id_restaurante, r.nombre
                """,
                (rs, n) -> new FavoritosPorRestaurante(rs.getInt("id_restaurante"), rs.getString("nombre"),
                        rs.getInt("usuarios"), rs.getInt("en_favoritos"), rs.getInt("por_visitar")),
                idRestaurante).stream().findFirst();
    }

    /**
     * P9 para UN restaurante (panel del dueño): platos que cuestan más que el promedio de ESE restaurante.
     * Se compara contra el promedio sin redondear; el redondeo es solo para mostrarlo.
     */
    public List<PlatoSobrePromedio> platosSobrePromedioDeRestaurante(int idRestaurante) {
        return jdbc.query("""
                SELECT p.id_plato, p.nombre AS plato, r.nombre AS restaurante, p.precio,
                       ROUND(a.promedio, 2) AS precio_promedio
                  FROM plato p
                  JOIN restaurante r ON r.id_restaurante = p.id_restaurante
                  JOIN (SELECT id_restaurante, AVG(precio) AS promedio
                          FROM plato WHERE id_restaurante = ? GROUP BY id_restaurante) a
                    ON a.id_restaurante = p.id_restaurante
                 WHERE p.precio > a.promedio
                 ORDER BY p.precio DESC, p.nombre
                """,
                (rs, n) -> new PlatoSobrePromedio(rs.getInt("id_plato"), rs.getString("plato"),
                        rs.getString("restaurante"), rs.getBigDecimal("precio"),
                        rs.getBigDecimal("precio_promedio")),
                idRestaurante);
    }

    /** P8: los cinco platos más caros del catálogo (a igual precio, orden alfabético). */
    public List<PlatoCaro> platosMasCaros() {
        return jdbc.query("""
                SELECT p.id_plato, p.nombre AS plato, r.nombre AS restaurante, p.precio
                  FROM plato p
                  JOIN restaurante r ON r.id_restaurante = p.id_restaurante
                 ORDER BY p.precio DESC, p.nombre
                 LIMIT 5
                """,
                (rs, n) -> new PlatoCaro(rs.getInt("id_plato"), rs.getString("plato"),
                        rs.getString("restaurante"), rs.getBigDecimal("precio")));
    }

    /**
     * P9: platos más caros que el precio promedio de los platos de SU restaurante.
     * Se compara contra el promedio sin redondear; el redondeo es solo para mostrarlo.
     */
    public List<PlatoSobrePromedio> platosSobrePromedioDeSuRestaurante() {
        return jdbc.query("""
                SELECT p.id_plato, p.nombre AS plato, r.nombre AS restaurante, p.precio,
                       ROUND(a.promedio, 2) AS precio_promedio
                  FROM plato p
                  JOIN restaurante r ON r.id_restaurante = p.id_restaurante
                  JOIN (SELECT id_restaurante, AVG(precio) AS promedio
                          FROM plato GROUP BY id_restaurante) a
                    ON a.id_restaurante = p.id_restaurante
                 WHERE p.precio > a.promedio
                 ORDER BY r.nombre, p.precio DESC, p.nombre
                """,
                (rs, n) -> new PlatoSobrePromedio(rs.getInt("id_plato"), rs.getString("plato"),
                        rs.getString("restaurante"), rs.getBigDecimal("precio"),
                        rs.getBigDecimal("precio_promedio")));
    }

    /**
     * P10: usuarios con más comentarios que el promedio de comentarios por usuario de TODA la plataforma.
     * El promedio es (comentarios totales) / (usuarios registrados): los que no han comentado cuentan como 0.
     * Se cuentan todos los comentarios escritos, también los que el administrador ocultó.
     */
    public List<UsuarioActivo> usuariosMasActivos() {
        return jdbc.query("""
                WITH por_usuario AS (
                    SELECT u.id_usuario, u.nombre, COUNT(c.id_comentario) AS comentarios
                      FROM usuario u
                      LEFT JOIN comentario c ON c.id_usuario = u.id_usuario
                     GROUP BY u.id_usuario, u.nombre),
                promedio AS (SELECT AVG(comentarios) AS valor FROM por_usuario)
                SELECT pu.id_usuario, pu.nombre, pu.comentarios, ROUND(pr.valor, 2) AS promedio_plataforma
                  FROM por_usuario pu CROSS JOIN promedio pr
                 WHERE pu.comentarios > pr.valor
                 ORDER BY pu.comentarios DESC, pu.nombre
                """,
                (rs, n) -> new UsuarioActivo(rs.getInt("id_usuario"), rs.getString("nombre"),
                        rs.getInt("comentarios"), rs.getBigDecimal("promedio_plataforma")));
    }
}
