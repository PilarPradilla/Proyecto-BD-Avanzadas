

-- =====================================================================
-- PARTE 1: PRUEBAS DE RESTRICCIONES DECLARATIVAS 
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1.1 Prueba de CHECK (RN-07: precio > 0)
-- ---------------------------------------------------------------------
INSERT INTO plato (id_restaurante, nombre, descripcion, precio) 
SELECT id_restaurante, 'Plato de prueba', 'Precio negativo', -5000 
  FROM restaurante WHERE nombre = 'Verde Vivo';

-- ---------------------------------------------------------------------
-- 1.2 Prueba de FOREIGN KEY (RN-06: plato pertenece a restaurante existente)
-- ---------------------------------------------------------------------
INSERT INTO plato (id_restaurante, nombre, precio) 
VALUES (9999, 'Plato huérfano', 15000);

-- ---------------------------------------------------------------------
-- 1.3 Prueba de UNIQUE (RN-02: correo único)
-- ---------------------------------------------------------------------
INSERT INTO usuario (nombre, correo, contrasena_hash) 
VALUES ('Otro Juan', 'juan.ramirez@gmail.com', 'hash_falso');


-- =====================================================================
-- PARTE 2: PRUEBAS DE CASOS DE USO 
-- =====================================================================

-- ---------------------------------------------------------------------
-- 2.1 PRUEBAS DE RF-07 (Registrar reseña)
-- ---------------------------------------------------------------------

-- Ejecutar y esperar: CALL. Luego hacer el SELECT de verificación de abajo.
CALL pr_registrar_resena(12, 8, 4::smallint, 5::smallint, 3::smallint, 4::smallint, 'Muy buena hamburguesa para el precio, la atención fue rápida y amable.');

-- Verificación: Sakura debe tener 5 calificaciones y promedio 4.10
SELECT nombre, promedio_general, total_calificaciones 
  FROM restaurante WHERE id_restaurante = 8;

-- 2.1.2 ERROR: Usuario suspendido (RN-14)
-- Ejecutar y esperar: ERROR: El usuario 14 está suspendido y no puede registrar reseñas
CALL pr_registrar_resena(14, 5, 5::smallint, 5::smallint, 5::smallint, 5::smallint, 'Texto de prueba');

-- 2.1.3 ERROR: Calificación duplicada (UNIQUE)
-- Ejecutar y esperar: ERROR: El usuario 12 ya calificó el restaurante 8
CALL pr_registrar_resena(12, 8, 4::smallint, 4::smallint, 4::smallint, 4::smallint, 'Segundo intento');


-- ---------------------------------------------------------------------
-- 2.2 PRUEBAS DE RF-18 (Modificar calificación)
-- ---------------------------------------------------------------------

-- 2.2.1 ÉXITO (Modificar la calificación de Daniel en Sakura, bajar a 1)
-- Ejecutar y esperar: CALL. El promedio debe bajar a 3.50 y el total mantenerse en 5.
CALL pr_modificar_calificacion_restaurante(12, 8, 1::smallint, 1::smallint, 1::smallint, 1::smallint);

-- Verificación: Sakura debe tener 5 calificaciones y promedio 3.50
SELECT nombre, promedio_general, total_calificaciones 
  FROM restaurante WHERE id_restaurante = 8;

-- 2.2.2 ERROR: Modificar una calificación que no existe (Daniel no calificó Trattoria)
-- Ejecutar y esperar: ERROR: El usuario 12 no tiene una calificación registrada para el restaurante 1
CALL pr_modificar_calificacion_restaurante(12, 1, 4::smallint, 4::smallint, 4::smallint, 4::smallint);


-- ---------------------------------------------------------------------
-- 2.3 PRUEBAS DE RF-10 (Registrar restaurante con menú)
-- ---------------------------------------------------------------------

-- 2.3.1 ÉXITO (Registrar restaurante con 2 platos)
-- Ejecutar y esperar: CALL. Los restaurantes suben a 11 y los platos a 56.
CALL pr_registrar_restaurante_con_menu(
    NULL, 'Wok Oriental', 'China', 'Calle 100 # 15-20', 'Chapinero', '601 555 0201', 
    '12:00', '22:00', 
    '[{"nombre": "Arroz frito", "descripcion": "Especial", "precio": 28000}, 
      {"nombre": "Pollo agridulce", "descripcion": "Crujiente", "precio": 32000}]'::jsonb
);

-- 2.3.2 ERROR: Transacción fallida por precio <= 0 en el segundo plato
-- Ejecutar y esperar: ERROR: El plato Malo debe tener un precio mayor que cero
CALL pr_registrar_restaurante_con_menu(
    NULL, 'Restaurante Fallido', 'Otros', 'Calle 9 # 9-9', 'Centro', NULL, 
    '10:00', '20:00', 
    '[{"nombre": "Bueno", "precio": 10000}, 
      {"nombre": "Malo", "precio": 0}]'::jsonb
);

-- Verificación (Transacción): No debe existir el restaurante fallido
SELECT * FROM restaurante WHERE nombre = 'Restaurante Fallido';
-- Resultado esperado: 0 filas


-- =====================================================================
-- PARTE 3: PRUEBAS DIRECTAS DE TRIGGERS
-- =====================================================================

-- ---------------------------------------------------------------------
-- 3.1 TRIGGER RN-13 (AFTER: actualizar promedio)
-- ---------------------------------------------------------------------
-- Insertamos una calificación directa (usuario 6 en Trattoria, id 1)
INSERT INTO calificacion_restaurante (id_usuario, id_restaurante, sabor, atencion_cliente, ambiente, limpieza) 
VALUES (6, 1, 5, 5, 5, 5);

-- Verificar que el promedio de Trattoria subió y el total aumentó
SELECT nombre, promedio_general, total_calificaciones 
  FROM restaurante WHERE id_restaurante = 1;

-- ---------------------------------------------------------------------
-- 3.2 TRIGGER RN-14 (BEFORE: bloqueo de suspendidos)
-- ---------------------------------------------------------------------
-- Ejecutar y esperar: ERROR: El usuario 14 está suspendido y no puede realizar esta operación
INSERT INTO voto_ocasion (id_usuario, id_restaurante, id_ocasion) 
VALUES (14, 1, 1);

-- ---------------------------------------------------------------------
-- 3.3 TRIGGER RN-15 (AFTER: historial de precios)
-- ---------------------------------------------------------------------
-- 1. Ver cuántas filas hay en el historial actualmente
SELECT COUNT(*) AS filas_historial_antes FROM historial_precio_plato;

-- 2. Cambiar el precio del plato 1 (Lasaña) forzando el ID del dueño (3)
UPDATE plato 
   SET precio = precio + 1000, 
       id_usuario_modifico = 3 
 WHERE id_plato = 1;

-- 3. Verificar que el historial subió en 1 y que capturó el precio anterior y nuevo
SELECT COUNT(*) AS filas_historial_despues FROM historial_precio_plato;
SELECT * FROM historial_precio_plato ORDER BY id_historial DESC LIMIT 1;