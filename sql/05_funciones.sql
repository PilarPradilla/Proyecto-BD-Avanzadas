-- =====================================================================
-- SABROSOMETRO - Proyecto Final Bases de Datos Avanzadas - ENTREGA FINAL
-- 05_funciones.sql  (ejecutar DESPUÉS de 01, 02 y 03)
-- Funciones almacenadas (STABLE: solo leen) + un procedimiento de mantenimiento.
-- Re-ejecutable: CREATE OR REPLACE.
-- =====================================================================
SET client_encoding = 'UTF8';

-- ---------------------------------------------------------------------
-- F1. Promedio general de un restaurante calculado desde las calificaciones
--     (misma fórmula que el trigger RN-13: media de los 4 criterios).
--     Sirve para auditar que el valor guardado en restaurante esté al día.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_promedio_restaurante(p_id_restaurante INT)
RETURNS NUMERIC LANGUAGE sql STABLE AS $$
    SELECT COALESCE(ROUND(AVG((sabor + atencion_cliente + ambiente + limpieza) / 4.0), 2), 0)
      FROM calificacion_restaurante
     WHERE id_restaurante = p_id_restaurante;
$$;

-- ---------------------------------------------------------------------
-- F2. Promedio de un criterio específico ('sabor','atencion','ambiente','limpieza')
-- ---------------------------------------------------------------------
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
    RETURN v;   -- NULL si aún no tiene calificaciones
END;
$$;

-- ---------------------------------------------------------------------
-- F3. ¿Está abierto el restaurante a una hora dada? (maneja horarios que
--     cruzan la medianoche, p. ej. 18:00 -> 02:00)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_esta_abierto(p_id_restaurante INT, p_hora TIME DEFAULT localtime)
RETURNS BOOLEAN LANGUAGE sql STABLE AS $$
    SELECT CASE WHEN hora_apertura < hora_cierre
                THEN p_hora >= hora_apertura AND p_hora < hora_cierre
                ELSE p_hora >= hora_apertura OR  p_hora < hora_cierre END
      FROM restaurante WHERE id_restaurante = p_id_restaurante;
$$;

-- ---------------------------------------------------------------------
-- F4. Ranking: mejores restaurantes con filtros opcionales (RF-03/04/05)
--     Exige un mínimo de calificaciones para que un solo 5 no gane.
-- ---------------------------------------------------------------------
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

-- ---------------------------------------------------------------------
-- F5. Historial de precios de un plato (RN-15), más reciente primero
-- ---------------------------------------------------------------------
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

-- ---------------------------------------------------------------------
-- F6. Ficha completa de un restaurante en JSON (para la aplicación)
-- ---------------------------------------------------------------------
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

-- ---------------------------------------------------------------------
-- P0. Mantenimiento: recalcula promedio y total de TODOS los restaurantes.
--     Se usa tras la carga masiva de 02_datos.sql (que se ejecutó antes de
--     existir el trigger RN-13) y como auditoría. Devuelve cuántos corrigió.
-- ---------------------------------------------------------------------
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
