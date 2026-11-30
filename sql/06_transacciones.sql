-- =====================================================================
-- SABROSOMETRO - Proyecto Final Bases de Datos Avanzadas - ENTREGA FINAL
-- 06_transacciones.sql  (ejecutar DESPUÉS de 01-05)
-- Dos procedimientos transaccionales nuevos + demostraciones de BEGIN /
-- COMMIT / ROLLBACK / SAVEPOINT. Las demostraciones están en
-- 06b_demo_transacciones.sql (se corren aparte, con su salida real).
-- =====================================================================
SET client_encoding = 'UTF8';

-- ---------------------------------------------------------------------
-- CORRECCIÓN al trigger RN-14 de la Entrega 2 (detectada al probar T1):
-- trg_usuario_no_suspendido_comentario disparaba en CUALQUIER UPDATE, así que
-- el administrador no podía ocultar (visible=false) los comentarios de un
-- usuario ya suspendido, que es justamente la moderación de RF-09.
-- Ahora solo valida al INSERTAR o al cambiar el texto del comentario.
-- ---------------------------------------------------------------------
DROP TRIGGER IF EXISTS trg_usuario_no_suspendido_comentario ON comentario;
CREATE TRIGGER trg_usuario_no_suspendido_comentario
BEFORE INSERT OR UPDATE OF texto ON comentario
FOR EACH ROW
EXECUTE FUNCTION fn_usuario_no_suspendido();

-- ---------------------------------------------------------------------
-- T1. pr_suspender_usuario: moderación atómica (RF-09, RN-04, RN-14)
--     Suspende al usuario Y oculta todos sus comentarios. O ambas cosas o ninguna.
--     Solo un administrador activo puede hacerlo.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE pr_suspender_usuario(
    p_id_admin INT, p_id_usuario INT, INOUT p_comentarios_ocultos INT DEFAULT 0)
LANGUAGE plpgsql AS $$
DECLARE v_rol VARCHAR; v_estado VARCHAR; v_rol_obj VARCHAR; v_estado_obj VARCHAR;
BEGIN
    SELECT rol, estado INTO v_rol, v_estado FROM usuario WHERE id_usuario = p_id_admin;
    IF NOT FOUND OR v_rol <> 'administrador' OR v_estado <> 'activo' THEN
        RAISE EXCEPTION 'Solo un administrador activo puede suspender usuarios (id=%)', p_id_admin;
    END IF;

    -- Bloqueo de la fila del usuario objetivo: dos admins no lo suspenden a la vez
    SELECT rol, estado INTO v_rol_obj, v_estado_obj
      FROM usuario WHERE id_usuario = p_id_usuario FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'El usuario % no existe', p_id_usuario; END IF;
    IF v_rol_obj = 'administrador' THEN
        RAISE EXCEPTION 'No se puede suspender a un administrador';
    END IF;
    IF v_estado_obj = 'suspendido' THEN
        RAISE EXCEPTION 'El usuario % ya está suspendido', p_id_usuario;
    END IF;

    UPDATE usuario SET estado = 'suspendido' WHERE id_usuario = p_id_usuario;
    UPDATE comentario SET visible = false WHERE id_usuario = p_id_usuario AND visible;
    GET DIAGNOSTICS p_comentarios_ocultos = ROW_COUNT;
END;
$$;

-- ---------------------------------------------------------------------
-- T2. pr_ajustar_precios_menu: sube/baja todos los precios de un menú un %
--     (RF-12, RN-07, RN-15). Es todo-o-nada: si un precio resultante deja de
--     ser válido (<= 0 o desborda NUMERIC(10,2)), se revierte el menú completo.
--     El trigger RN-15 deja el historial de cada plato modificado.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE pr_ajustar_precios_menu(
    p_id_dueno INT, p_id_restaurante INT, p_porcentaje NUMERIC, INOUT p_platos_modificados INT DEFAULT 0)
LANGUAGE plpgsql AS $$
DECLARE v_dueno INT;
BEGIN
    SELECT id_dueno INTO v_dueno FROM restaurante WHERE id_restaurante = p_id_restaurante FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'El restaurante % no existe', p_id_restaurante; END IF;
    IF v_dueno IS DISTINCT FROM p_id_dueno THEN
        RAISE EXCEPTION 'El usuario % no es el dueño del restaurante %', p_id_dueno, p_id_restaurante;
    END IF;
    IF p_porcentaje <= -100 THEN
        RAISE EXCEPTION 'Un ajuste de % %% dejaría precios <= 0', p_porcentaje;
    END IF;

    UPDATE plato
       SET precio = ROUND(precio * (1 + p_porcentaje / 100.0), 2),
           id_usuario_modifico = p_id_dueno
     WHERE id_restaurante = p_id_restaurante;
    GET DIAGNOSTICS p_platos_modificados = ROW_COUNT;
END;
$$;
