-- TRIGGER FUNCTION: fn_actualizar_promedio_restaurante (RN-13, AFTER)
-- Se ejecuta después de insertar, modificar o borrar una calificación de restaurante.
-- Recalcula promedio_general y total_calificaciones del restaurante.
-- Bloquea primero la fila del restaurante (FOR UPDATE): sin eso, dos reseñas
-- simultáneas se pisaban y total_calificaciones quedaba 1 menos (actualización perdida).
CREATE OR REPLACE FUNCTION fn_actualizar_promedio_restaurante()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_id_restaurante INT;
BEGIN
    IF TG_OP = 'DELETE' THEN v_id_restaurante := OLD.id_restaurante;
    ELSE                      v_id_restaurante := NEW.id_restaurante;
    END IF;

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
