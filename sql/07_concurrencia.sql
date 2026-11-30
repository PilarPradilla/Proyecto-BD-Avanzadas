-- =====================================================================
-- SABROSOMETRO - Proyecto Final Bases de Datos Avanzadas - ENTREGA FINAL
-- 07_concurrencia.sql  (ejecutar DESPUÉS de 01-06)
-- Corrección de concurrencia del trigger RN-13.
--
-- PROBLEMA (READ COMMITTED, nivel por defecto de PostgreSQL): dos clientes
-- califican el MISMO restaurante a la vez. Cada trigger calcula AVG/COUNT con
-- la "foto" de datos que vio al empezar su sentencia, sin ver la calificación
-- aún no confirmada de la otra sesión. La segunda en escribir pisa a la
-- primera y total_calificaciones queda 1 menos (lost update).
--
-- SOLUCIÓN: antes de recalcular se toma un bloqueo exclusivo sobre la fila del
-- restaurante (SELECT ... FOR UPDATE). Las calificaciones del mismo restaurante
-- se serializan; el UPDATE siguiente es una sentencia nueva y ya ve la
-- calificación confirmada por la sesión anterior. Restaurantes distintos no
-- se bloquean entre sí.
-- =====================================================================
SET client_encoding = 'UTF8';

CREATE OR REPLACE FUNCTION fn_actualizar_promedio_restaurante()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_id_restaurante INT;
BEGIN
    IF TG_OP = 'DELETE' THEN v_id_restaurante := OLD.id_restaurante;
    ELSE                      v_id_restaurante := NEW.id_restaurante;
    END IF;

    -- Bloqueo de la fila del restaurante: serializa las calificaciones concurrentes
    PERFORM 1 FROM restaurante WHERE id_restaurante = v_id_restaurante FOR UPDATE;

    UPDATE restaurante r
       SET promedio_general = COALESCE((
               SELECT ROUND(AVG((c.sabor + c.atencion_cliente + c.ambiente + c.limpieza) / 4.0), 2)
                 FROM calificacion_restaurante c WHERE c.id_restaurante = v_id_restaurante), 0),
           total_calificaciones = (SELECT COUNT(*) FROM calificacion_restaurante c
                                    WHERE c.id_restaurante = v_id_restaurante)
     WHERE r.id_restaurante = v_id_restaurante;
    RETURN NULL;
END;
$$;
