-- 05_funciones.sql: funciones almacenadas (ejecutar después de 01, 02 y 03)

-- Promedio general de un restaurante (misma fórmula del trigger RN-13)
CREATE OR REPLACE FUNCTION fn_promedio_restaurante(p_id_restaurante INT)
RETURNS NUMERIC LANGUAGE sql STABLE AS $$
    SELECT COALESCE(ROUND(AVG((sabor + atencion_cliente + ambiente + limpieza) / 4.0), 2), 0)
      FROM calificacion_restaurante
     WHERE id_restaurante = p_id_restaurante;
$$;

-- Promedio de un solo criterio: sabor, atencion, ambiente o limpieza
CREATE OR REPLACE FUNCTION fn_promedio_criterio(p_id_restaurante INT, p_criterio TEXT)
RETURNS NUMERIC LANGUAGE plpgsql STABLE AS $$
DECLARE v NUMERIC;
BEGIN
    IF p_criterio NOT IN ('sabor','atencion','ambiente','limpieza') THEN
        RAISE EXCEPTION 'Criterio inválido: % (use sabor, atencion, ambiente o limpieza)', p_criterio;
    END IF;
    SELECT ROUND(AVG(CASE p_criterio
                        WHEN 'sabor'    THEN sabor
                        WHEN 'atencion' THEN atencion_cliente
                        WHEN 'ambiente' THEN ambiente
                        ELSE limpieza END), 2)
      INTO v
      FROM calificacion_restaurante
     WHERE id_restaurante = p_id_restaurante;
    RETURN v;
END;
$$;

-- ¿Está abierto a esa hora? Sirve también si el horario cruza la medianoche
CREATE OR REPLACE FUNCTION fn_esta_abierto(p_id_restaurante INT, p_hora TIME DEFAULT localtime)
RETURNS BOOLEAN LANGUAGE sql STABLE AS $$
    SELECT CASE WHEN hora_apertura < hora_cierre
                THEN p_hora >= hora_apertura AND p_hora < hora_cierre
                ELSE p_hora >= hora_apertura OR  p_hora < hora_cierre END
      FROM restaurante WHERE id_restaurante = p_id_restaurante;
$$;

-- Mejores restaurantes, con filtros opcionales por zona y tipo de comida
CREATE OR REPLACE FUNCTION fn_top_restaurantes(
    p_zona TEXT DEFAULT NULL, p_tipo TEXT DEFAULT NULL,
    p_min_calificaciones INT DEFAULT 1, p_limite INT DEFAULT 5)
RETURNS TABLE (posicion BIGINT, id_restaurante INT, nombre VARCHAR, tipo_comida VARCHAR,
               zona VARCHAR, promedio_general NUMERIC, total_calificaciones INT)
LANGUAGE sql STABLE AS $$
    SELECT ROW_NUMBER() OVER (ORDER BY r.promedio_general DESC, r.total_calificaciones DESC, r.nombre),
           r.id_restaurante, r.nombre, r.tipo_comida, r.zona, r.promedio_general, r.total_calificaciones
      FROM restaurante r
     WHERE (p_zona IS NULL OR r.zona = p_zona)
       AND (p_tipo IS NULL OR r.tipo_comida = p_tipo)
       AND r.total_calificaciones >= p_min_calificaciones
     ORDER BY r.promedio_general DESC, r.total_calificaciones DESC, r.nombre
     LIMIT p_limite;
$$;

-- Historial de precios de un plato (RN-15)
CREATE OR REPLACE FUNCTION fn_historial_plato(p_id_plato INT)
RETURNS TABLE (fecha TIMESTAMP, usuario VARCHAR, precio_anterior NUMERIC,
               precio_nuevo NUMERIC, variacion_pct NUMERIC)
LANGUAGE sql STABLE AS $$
    SELECT h.fecha, u.nombre, h.precio_anterior, h.precio_nuevo,
           ROUND((h.precio_nuevo - h.precio_anterior) * 100.0 / h.precio_anterior, 1)
      FROM historial_precio_plato h JOIN usuario u ON u.id_usuario = h.id_usuario
     WHERE h.id_plato = p_id_plato
     ORDER BY h.fecha DESC, h.id_historial DESC;
$$;

-- Ficha de un restaurante en JSON
CREATE OR REPLACE FUNCTION fn_ficha_restaurante(p_id_restaurante INT)
RETURNS JSONB LANGUAGE sql STABLE AS $$
    SELECT jsonb_build_object(
        'id', r.id_restaurante, 'nombre', r.nombre, 'tipo', r.tipo_comida, 'zona', r.zona,
        'promedio_general', r.promedio_general, 'total_calificaciones', r.total_calificaciones,
        'criterios', jsonb_build_object(
            'sabor',    fn_promedio_criterio(r.id_restaurante, 'sabor'),
            'atencion', fn_promedio_criterio(r.id_restaurante, 'atencion'),
            'ambiente', fn_promedio_criterio(r.id_restaurante, 'ambiente'),
            'limpieza', fn_promedio_criterio(r.id_restaurante, 'limpieza')),
        'precio_promedio', (SELECT ROUND(AVG(precio), 2) FROM plato p WHERE p.id_restaurante = r.id_restaurante),
        'ocasion_mas_votada', (SELECT o.nombre FROM voto_ocasion v JOIN ocasion o USING (id_ocasion)
                                WHERE v.id_restaurante = r.id_restaurante
                                GROUP BY o.nombre ORDER BY COUNT(*) DESC, o.nombre LIMIT 1),
        'comentarios_visibles', (SELECT COUNT(*) FROM comentario c
                                  WHERE c.id_restaurante = r.id_restaurante AND c.visible))
      FROM restaurante r WHERE r.id_restaurante = p_id_restaurante;
$$;

-- Recalcula promedio y total de todos los restaurantes.
-- Los datos de 02 se cargaron antes de existir el trigger RN-13, por eso se llama al final.
CREATE OR REPLACE PROCEDURE pr_recalcular_promedios(INOUT p_corregidos INT DEFAULT 0)
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE restaurante r
       SET promedio_general     = fn_promedio_restaurante(r.id_restaurante),
           total_calificaciones = (SELECT COUNT(*) FROM calificacion_restaurante c
                                    WHERE c.id_restaurante = r.id_restaurante)
     WHERE r.promedio_general     IS DISTINCT FROM fn_promedio_restaurante(r.id_restaurante)
        OR r.total_calificaciones IS DISTINCT FROM (SELECT COUNT(*) FROM calificacion_restaurante c
                                                     WHERE c.id_restaurante = r.id_restaurante);
    GET DIAGNOSTICS p_corregidos = ROW_COUNT;
END;
$$;

CALL pr_recalcular_promedios();
