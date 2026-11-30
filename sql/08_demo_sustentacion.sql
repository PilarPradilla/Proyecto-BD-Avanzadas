-- =====================================================================
-- SABROSOMETRO - guion de demo para la sustentación (~8 min)
-- Ejecutar en psql o pgAdmin, sección por sección, sobre la BD recién
-- creada con 01,02,03,05,06,07. Usuarios: 1 admin Diana · 3 dueño Carlos
-- 6 Juan · 8 Andrés · 13 Paula · 14 Mauricio (SUSPENDIDO). Restaurante 6 = Al Zaatar (sin reseñas).
-- =====================================================================
\echo '=== 1. DATOS: filas por tabla'
SELECT 'usuario' t, count(*) FROM usuario UNION ALL SELECT 'restaurante', count(*) FROM restaurante
UNION ALL SELECT 'plato', count(*) FROM plato UNION ALL SELECT 'calificacion_restaurante', count(*) FROM calificacion_restaurante
UNION ALL SELECT 'comentario', count(*) FROM comentario UNION ALL SELECT 'voto_ocasion', count(*) FROM voto_ocasion;

\echo '=== 2. FUNCIONES'
SELECT * FROM fn_top_restaurantes(NULL, NULL, 3, 3);
SELECT fn_esta_abierto(1, '10:00') AS abierto_10am, fn_esta_abierto(1, '03:00') AS abierto_3am;
SELECT jsonb_pretty(fn_ficha_restaurante(3));

\echo '=== 3. PROCEDIMIENTO RF-07 + TRIGGER AFTER RN-13 (el promedio se actualiza solo)'
SELECT promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;
CALL pr_registrar_resena(6, 6, 5::smallint, 5::smallint, 4::smallint, 5::smallint, 'Delicioso, volveré');
SELECT promedio_general, total_calificaciones FROM restaurante WHERE id_restaurante = 6;

\echo '=== 4. TRIGGER BEFORE RN-14: un usuario suspendido no puede reseñar (debe fallar)'
CALL pr_registrar_resena(14, 6, 1::smallint, 1::smallint, 1::smallint, 1::smallint, NULL);
INSERT INTO comentario (id_usuario, id_restaurante, texto) VALUES (14, 6, 'intento saltarme el procedimiento');

\echo '=== 5. TRIGGER AFTER RN-15: historial de precios automático'
CALL pr_ajustar_precios_menu(3, 3, 5);
SELECT * FROM fn_historial_plato(11);

\echo '=== 6. TRANSACCIÓN: todo o nada'
SELECT count(*) AS historial_antes FROM historial_precio_plato;
CALL pr_ajustar_precios_menu(3, 3, 99999999999);   -- desborda NUMERIC(10,2): se revierte el menú completo
SELECT count(*) AS historial_despues FROM historial_precio_plato;
BEGIN;
CALL pr_suspender_usuario(1, 13);
SELECT estado FROM usuario WHERE id_usuario = 13;
ROLLBACK;
SELECT estado FROM usuario WHERE id_usuario = 13;

\echo '=== 7. CONCURRENCIA: en terminal aparte -> ./run_concurrencia.sh Sabrosometro'
