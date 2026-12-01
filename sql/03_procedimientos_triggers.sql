-- =====================================================================
-- PARTE 1: CASOS DE USO
-- =====================================================================

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO: pr_registrar_resena            (RF-07)
-- Se ejecuta cuando un cliente envía una reseña nueva de un restaurante
-- (CALL pr_registrar_resena(...)), normalmente desde la capa de servicio.
-- Registra en una sola operación la calificación por criterios
-- (sabor, atención, ambiente, limpieza) y, si tiene, el comentario.
-- Garantiza que los criterios estén entre 1 y 5, el usuario exista y no
-- esté suspendido, el restaurante exista y no haya calificación duplicada.
-- Si cualquier validación falla se lanza una excepción y no se inserta
-- nada (la calificación y el comentario quedan todo-o-nada).
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE pr_registrar_resena(
    p_id_usuario       INT,
    p_id_restaurante   INT,
    p_sabor            SMALLINT,
    p_atencion         SMALLINT,
    p_ambiente         SMALLINT,
    p_limpieza         SMALLINT,
    p_comentario       TEXT DEFAULT NULL
)
LANGUAGE plpgsql AS $$
DECLARE
    v_estado VARCHAR(12); -- estado del usuario
BEGIN
    -- validar que los cuatro criterios estén en el rango 1 a 5
    IF p_sabor NOT BETWEEN 1 AND 5 OR p_atencion NOT BETWEEN 1 AND 5
       OR p_ambiente NOT BETWEEN 1 AND 5 OR p_limpieza NOT BETWEEN 1 AND 5 THEN
        RAISE EXCEPTION 'Los criterios deben ser enteros entre 1 y 5 (sabor=%, atención=%, ambiente=%, limpieza=%)',
            p_sabor, p_atencion, p_ambiente, p_limpieza;
    END IF;

    -- el usuario debe existir y no estar suspendido
    SELECT estado INTO v_estado FROM usuario WHERE id_usuario = p_id_usuario;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no existe', p_id_usuario;
    END IF;
    IF v_estado = 'suspendido' THEN
        RAISE EXCEPTION 'El usuario % está suspendido y no puede registrar reseñas', p_id_usuario;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM restaurante WHERE id_restaurante = p_id_restaurante) THEN
        RAISE EXCEPTION 'El restaurante % no existe', p_id_restaurante;
    END IF;

    -- si ya calificó, no se duplica, se modifica 
    IF EXISTS (SELECT 1 FROM calificacion_restaurante
                WHERE id_usuario = p_id_usuario
                  AND id_restaurante = p_id_restaurante) THEN
        RAISE EXCEPTION 'El usuario % ya calificó el restaurante %',
    	p_id_usuario, p_id_restaurante;
    END IF;

    -- Inserción 1: calificación 
    INSERT INTO calificacion_restaurante
           (id_usuario, id_restaurante, sabor, atencion_cliente, ambiente, limpieza)
    VALUES (p_id_usuario, p_id_restaurante, p_sabor, p_atencion, p_ambiente, p_limpieza);

    -- Inserción 2: comentario opcional
    IF p_comentario IS NOT NULL AND length(trim(p_comentario)) > 0 THEN
        INSERT INTO comentario (id_usuario, id_restaurante, texto)
        VALUES (p_id_usuario, p_id_restaurante, p_comentario);
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO: pr_modificar_calificacion_restaurante   (RF-18)
-- Se ejecuta cuando un cliente edita la calificación que ya había dado
-- a un restaurante (CALL pr_modificar_calificacion_restaurante(...)).
-- Actualiza los cuatro criterios y la fecha de la calificación.
-- Garantiza que los nuevos valores estén entre 1 y 5, que el usuario no
-- esté suspendido, que el restaurante exista y que realmente exista una
-- calificación previa que modificar. El promedio del restaurante se
-- recalcula solo gracias a trg_actualizar_promedio_restaurante.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE pr_modificar_calificacion_restaurante(
    p_id_usuario     INT,
    p_id_restaurante INT,
    p_sabor          SMALLINT,
    p_atencion       SMALLINT,
    p_ambiente       SMALLINT,
    p_limpieza       SMALLINT
)
LANGUAGE plpgsql AS $$
DECLARE
    v_estado VARCHAR(12); -- estado del usuario
BEGIN
    -- validar que los cuatro criterios estén en el rango 1 a 5
    IF p_sabor NOT BETWEEN 1 AND 5 OR p_atencion NOT BETWEEN 1 AND 5
       OR p_ambiente NOT BETWEEN 1 AND 5 OR p_limpieza NOT BETWEEN 1 AND 5 THEN
        RAISE EXCEPTION 'Los criterios deben ser enteros entre 1 y 5 (sabor=%, atención=%, ambiente=%, limpieza=%)',
            p_sabor, p_atencion, p_ambiente, p_limpieza;
    END IF;

    -- Usuario existe y no está suspendido
    SELECT estado INTO v_estado FROM usuario WHERE id_usuario = p_id_usuario;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no existe', p_id_usuario;
    END IF;
    IF v_estado = 'suspendido' THEN
        RAISE EXCEPTION 'El usuario % está suspendido y no puede modificar calificaciones', p_id_usuario;
    END IF;

    -- Restaurante existe
    IF NOT EXISTS (SELECT 1 FROM restaurante WHERE id_restaurante = p_id_restaurante) THEN
        RAISE EXCEPTION 'El restaurante % no existe', p_id_restaurante;
    END IF;

    -- Modificación 
    UPDATE calificacion_restaurante
       SET fecha = CURRENT_DATE,
           sabor = p_sabor,
           atencion_cliente = p_atencion,
           ambiente = p_ambiente,
           limpieza = p_limpieza
     WHERE id_usuario = p_id_usuario
       AND id_restaurante = p_id_restaurante;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no tiene una calificación registrada para el restaurante %',
            p_id_usuario, p_id_restaurante;
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO: pr_registrar_restaurante_con_menu   (RF-10)
-- RF-10: registrar un restaurante con los platos iniciales de su menú
-- Se ejecuta cuando el administrador registra un restaurante nuevo junto
-- con los platos iniciales de su menú
-- (CALL pr_registrar_restaurante_con_menu(...)).
-- Los platos llegan en un arreglo JSONB, por ejemplo:
--   [{"nombre": "Bandeja paisa", "descripcion": "...", "precio": 25000}]
-- Inserta el restaurante y todos sus platos en una sola operación.
-- Garantiza que no haya restaurantes duplicados, que el dueño (si se
-- indica) tenga rol 'dueño', que el menú no esté vacío y que cada plato
-- tenga nombre y precio mayor que cero. Si algo falla, no se inserta nada.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE pr_registrar_restaurante_con_menu(
    p_id_dueno       INT,             
    p_nombre         VARCHAR(120),
    p_tipo_comida    VARCHAR(60),
    p_direccion      VARCHAR(200),
    p_zona           VARCHAR(60),
    p_telefono       VARCHAR(20),
    p_hora_apertura  TIME,
    p_hora_cierre    TIME,
    p_platos         JSONB            
)
LANGUAGE plpgsql AS $$
DECLARE
    v_id_restaurante INT;
    v_plato          JSONB;
    v_nombre_plato   VARCHAR(120);
    v_precio         NUMERIC(10,2);
BEGIN
    -- 1. Validaciones del restaurante
    IF p_nombre IS NULL OR length(trim(p_nombre)) = 0 THEN
        RAISE EXCEPTION 'El nombre del restaurante no puede estar vacío';
    END IF;
    IF p_direccion IS NULL OR length(trim(p_direccion)) = 0 THEN
        RAISE EXCEPTION 'La dirección del restaurante no puede estar vacía';
    END IF;
    IF p_hora_apertura = p_hora_cierre THEN
        RAISE EXCEPTION 'La hora de apertura y de cierre no pueden ser iguales';
    END IF;

    -- Si viene dueño, debe existir y tener rol dueño 
    IF p_id_dueno IS NOT NULL THEN
        IF NOT EXISTS (SELECT 1 FROM usuario
                        WHERE id_usuario = p_id_dueno
                          AND rol = 'dueño') THEN
            RAISE EXCEPTION 'El usuario % no existe o no tiene rol dueño', p_id_dueno;
        END IF;
    END IF;

    -- no duplicar restaurante
    IF EXISTS (SELECT 1 FROM restaurante
                WHERE nombre = p_nombre AND direccion = p_direccion) THEN
        RAISE EXCEPTION 'Ya existe un restaurante con nombre % en la dirección %',
            p_nombre, p_direccion;
    END IF;

    -- 2. El menú inicial no puede estar vacío
    IF p_platos IS NULL OR jsonb_array_length(p_platos) = 0 THEN
        RAISE EXCEPTION 'El menú inicial debe tener al menos un plato';
    END IF;

    -- 3. Insertar el restaurante
    INSERT INTO restaurante
           (id_dueno, nombre, tipo_comida, direccion, zona, telefono,
            hora_apertura, hora_cierre)
    VALUES (p_id_dueno, p_nombre, p_tipo_comida, p_direccion, p_zona, p_telefono,
            p_hora_apertura, p_hora_cierre)
    RETURNING id_restaurante INTO v_id_restaurante;

    -- 4. Insertar cada plato del menú 
    FOR v_plato IN SELECT * FROM jsonb_array_elements(p_platos)
    LOOP
        v_nombre_plato := v_plato ->> 'nombre';
        v_precio       := (v_plato ->> 'precio')::NUMERIC(10,2);

        IF v_nombre_plato IS NULL OR length(trim(v_nombre_plato)) = 0 THEN
            RAISE EXCEPTION 'Cada plato debe tener un nombre';
        END IF;
        IF v_precio IS NULL OR v_precio <= 0 THEN
            RAISE EXCEPTION 'El plato % debe tener un precio mayor que cero', v_nombre_plato;
        END IF;

        INSERT INTO plato (id_restaurante, nombre, descripcion, precio)
        VALUES (v_id_restaurante,
                v_nombre_plato,
                v_plato ->> 'descripcion',
                v_precio);
    END LOOP;

  
END;
$$;

-- =====================================================================
-- PARTE 2: TRIGGERS (REGLAS DE NEGOCIO)
-- =====================================================================

-- ---------------------------------------------------------------------
-- TRIGGER: trg_actualizar_promedio_restaurante      (RN-13)
-- FUNCIÓN: fn_actualizar_promedio_restaurante
-- RN-13: actualizar promedio_general y total_calificaciones del restaurante
-- Se dispara AFTER INSERT OR UPDATE OR DELETE, por cada fila, en la tabla
-- calificacion_restaurante.
-- Recalcula promedio_general y total_calificaciones del restaurante
-- afectado. El promedio de cada calificación es la media de sus cuatro
-- criterios, y el promedio del restaurante es la media de esos valores.
-- Garantiza que estos datos nunca queden desactualizados cuando se crea,
-- modifica o elimina una calificación. Si el restaurante se queda sin
-- calificaciones, el promedio vuelve a 0.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_actualizar_promedio_restaurante()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_id_restaurante INT;
BEGIN
    -- Según la operación, el restaurante afectado está en NEW o en OLD
    IF TG_OP = 'DELETE' THEN
        v_id_restaurante := OLD.id_restaurante;
    ELSE
        v_id_restaurante := NEW.id_restaurante;
    END IF;

    -- Recalcular promedio y total del restaurante afectado
    UPDATE restaurante r
       SET promedio_general = COALESCE((
               SELECT ROUND(AVG((c.sabor + c.atencion_cliente + c.ambiente + c.limpieza) / 4.0), 2)
                 FROM calificacion_restaurante c
                WHERE c.id_restaurante = v_id_restaurante
           ), 0),
           total_calificaciones = (
               SELECT COUNT(*)
                 FROM calificacion_restaurante c
                WHERE c.id_restaurante = v_id_restaurante
           )
     WHERE r.id_restaurante = v_id_restaurante;

    RETURN NULL;  
END;
$$;

CREATE TRIGGER trg_actualizar_promedio_restaurante
AFTER INSERT OR UPDATE OR DELETE ON calificacion_restaurante
FOR EACH ROW
EXECUTE FUNCTION fn_actualizar_promedio_restaurante();

-- ---------------------------------------------------------------------
-- TRIGGER: trg_historial_precio_plato               (RN-15)
-- FUNCIÓN: fn_historial_precio_plato
-- RN-15: registrar el historial de cambios de precio de un plato
-- Se dispara AFTER UPDATE OF precio, por cada fila, en la tabla plato
-- (solo cuando la sentencia UPDATE incluye la columna precio).
-- Inserta en historial_precio_plato el precio anterior, el nuevo, quién
-- hizo el cambio y la fecha y hora.
-- Garantiza la trazabilidad de todos los cambios de precio sin depender
-- de que la aplicación se acuerde de registrarlos.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_historial_precio_plato()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    -- Solo registra si el precio realmente cambió
    IF NEW.precio IS DISTINCT FROM OLD.precio THEN
        INSERT INTO historial_precio_plato
               (id_plato, id_usuario, precio_anterior, precio_nuevo, fecha)
        VALUES (OLD.id_plato,
                COALESCE(NEW.id_usuario_modifico, OLD.id_usuario_modifico),
                OLD.precio,
                NEW.precio,
                now());
    END IF;
    RETURN NULL;   -- AFTER: el retorno se ignora
END;
$$;

CREATE TRIGGER trg_historial_precio_plato
AFTER UPDATE OF precio ON plato
FOR EACH ROW
EXECUTE FUNCTION fn_historial_precio_plato();

-- ---------------------------------------------------------------------
-- TRIGGERS: trg_usuario_no_suspendido_*             (RN-14, RN-04, RNF-02)
-- FUNCIÓN: fn_usuario_no_suspendido
-- RN-14: un usuario con estado 'suspendido' no puede registrar
-- calificaciones, comentarios ni votos de ocasión.
--        Trigger BEFORE que rechaza la operación. (RN-04, RNF-02)
-- Se disparan BEFORE INSERT OR UPDATE, por cada fila, en las tablas
-- calificacion_restaurante, calificacion_plato, comentario y voto_ocasion.
-- Rechazan la operación si el usuario no existe o está suspendido.
-- Garantiza que un usuario suspendido no pueda calificar, comentar ni
-- votar por ninguna vía (aplicación, procedimientos o SQL directo), porque
-- la regla se aplica en la base de datos y no solo en la aplicación.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_usuario_no_suspendido()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_estado VARCHAR(12);
BEGIN
    SELECT estado INTO v_estado
      FROM usuario
     WHERE id_usuario = NEW.id_usuario;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario % no existe', NEW.id_usuario;
    END IF;

    IF v_estado = 'suspendido' THEN
        RAISE EXCEPTION 'El usuario % está suspendido y no puede realizar esta operación', NEW.id_usuario;
    END IF;

    RETURN NEW;   -- BEFORE: deja pasar la operación
END;
$$;

-- Un trigger BEFORE por cada tabla afectada por RN-14

-- Bloquea calificaciones de restaurante de usuarios suspendidos
CREATE TRIGGER trg_usuario_no_suspendido_calrest
BEFORE INSERT OR UPDATE ON calificacion_restaurante
FOR EACH ROW
EXECUTE FUNCTION fn_usuario_no_suspendido();

-- Bloquea calificaciones de plato de usuarios suspendidos
CREATE TRIGGER trg_usuario_no_suspendido_calplato
BEFORE INSERT OR UPDATE ON calificacion_plato
FOR EACH ROW
EXECUTE FUNCTION fn_usuario_no_suspendido();

-- Bloquea comentarios de usuarios suspendidos
CREATE TRIGGER trg_usuario_no_suspendido_comentario
BEFORE INSERT OR UPDATE ON comentario
FOR EACH ROW
EXECUTE FUNCTION fn_usuario_no_suspendido();

-- Bloquea votos de ocasión de usuarios suspendidos
CREATE TRIGGER trg_usuario_no_suspendido_voto
BEFORE INSERT OR UPDATE ON voto_ocasion
FOR EACH ROW
EXECUTE FUNCTION fn_usuario_no_suspendido();
