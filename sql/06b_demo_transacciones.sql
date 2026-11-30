-- =====================================================================
-- 06b_demo_transacciones.sql - demostraciones (ids de 02_datos.sql)
-- usuario 1 = admin Diana · 3 = dueño Carlos · 8 = Andrés · 14 = suspendido
-- restaurante 1 = Pan y Café La Esquina · 6 = Al Zaatar (sin calificaciones)
-- Ejecutar con: psql -a -d <bd> -f 06b_demo_transacciones.sql
-- =====================================================================
SET client_encoding = 'UTF8';
\echo '--- Estado inicial'
SELECT id_restaurante, promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;

\echo '=== D1. ATOMICIDAD con ROLLBACK: reseña de prueba y se deshace'
BEGIN;
CALL pr_registrar_resena(8, 6, 5::smallint, 5::smallint, 5::smallint, 5::smallint, 'Excelente');
SELECT 'dentro de la transacción' AS donde, promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;
ROLLBACK;
SELECT 'después del ROLLBACK' AS donde, promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;

\echo '=== D2. COMMIT: la reseña queda y el trigger RN-13 actualiza el promedio'
BEGIN;
CALL pr_registrar_resena(8, 6, 5::smallint, 4::smallint, 5::smallint, 4::smallint, 'Muy buen falafel');
COMMIT;
SELECT promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;

\echo '=== D3. SAVEPOINT: dos reseñas, la segunda falla y solo se deshace esa'
BEGIN;
CALL pr_registrar_resena(9, 6, 4::smallint, 4::smallint, 4::smallint, 4::smallint, NULL);
SAVEPOINT antes_segunda;
-- usuario 14 está suspendido: el trigger RN-14 / el procedimiento lo rechazan
CALL pr_registrar_resena(14, 6, 1::smallint, 1::smallint, 1::smallint, 1::smallint, NULL);
ROLLBACK TO SAVEPOINT antes_segunda;
COMMIT;
SELECT promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;

\echo '=== D4. TODO-O-NADA: suspender a un usuario y ocultar sus comentarios en una sola operación'
SELECT estado, (SELECT count(*) FROM comentario WHERE id_usuario = 8 AND visible) AS comentarios_visibles FROM usuario WHERE id_usuario = 8;
CALL pr_suspender_usuario(1, 8);
SELECT estado, (SELECT count(*) FROM comentario WHERE id_usuario = 8 AND visible) AS comentarios_visibles FROM usuario WHERE id_usuario = 8;
\echo '--- usuario ya suspendido, usuario inexistente y un cliente actuando como administrador (los tres deben fallar sin cambiar nada)'
CALL pr_suspender_usuario(1, 8);
CALL pr_suspender_usuario(1, 9999);
CALL pr_suspender_usuario(9, 10);
\echo '--- se revierte la demostración'
UPDATE usuario SET estado = 'activo' WHERE id_usuario = 8;
UPDATE comentario SET visible = true WHERE id_usuario = 8;

\echo '=== D5. pr_ajustar_precios_menu: +10 % y verificación del historial (RN-15)'
SELECT id_plato, nombre, precio FROM plato WHERE id_restaurante = 1 ORDER BY id_plato LIMIT 3;
CALL pr_ajustar_precios_menu(3, 1, 10);
SELECT id_plato, nombre, precio FROM plato WHERE id_restaurante = 1 ORDER BY id_plato LIMIT 3;
SELECT p.nombre, h.precio_anterior, h.precio_nuevo FROM historial_precio_plato h JOIN plato p USING (id_plato) WHERE p.id_restaurante = 1 ORDER BY h.id_historial LIMIT 3;

\echo '=== D6. ATOMICIDAD: ajuste que desborda NUMERIC(10,2) revierte TODO el menú'
SELECT count(*) AS historial_antes FROM historial_precio_plato;
CALL pr_ajustar_precios_menu(3, 1, 99999999999);
SELECT count(*) AS historial_despues FROM historial_precio_plato;
\echo '--- dueño equivocado'
CALL pr_ajustar_precios_menu(4, 1, 5);
