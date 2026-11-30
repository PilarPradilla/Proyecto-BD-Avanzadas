-- 07_concurrencia.sql: trigger RN-13 con bloqueo de fila (ejecutar después de 06)
-- Sin el bloqueo, dos reseñas simultáneas al mismo restaurante se pisaban
-- y total_calificaciones quedaba 1 menos. Con FOR UPDATE se hacen una tras otra.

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
