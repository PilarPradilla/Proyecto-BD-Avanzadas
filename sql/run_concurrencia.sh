#!/bin/bash
# Demostración de concurrencia con dos sesiones psql reales.
# Uso (como usuario con permiso sobre la BD):  ./run_concurrencia.sh <bd> [comando_psql]
# En el sandbox: ./run_concurrencia.sh final_conc "su postgres -c"
# Requiere haber ejecutado 01..06 en la BD. Deja la BD en el estado en que la encontró.
DB=${1:-sabrosometro}
Q() { psql -X -q -d "$DB" "$@"; }

echo "################ C1. LOST UPDATE con el trigger RN-13 de la Entrega 2 (sin bloqueo)"
Q -c "DELETE FROM calificacion_restaurante WHERE id_restaurante=6" -c "UPDATE restaurante SET promedio_general=0,total_calificaciones=0 WHERE id_restaurante=6"
( Q <<'S'
\echo '[A] BEGIN; Juan califica Al Zaatar (restaurante 6)'
BEGIN;
CALL pr_registrar_resena(6, 6, 5::smallint,5::smallint,5::smallint,5::smallint, NULL);
SELECT pg_sleep(3);
\echo '[A] COMMIT (3 s después)'
COMMIT;
S
) &
sleep 1
( Q <<'S'
\echo '[B] (1 s después) María califica el MISMO restaurante: su UPDATE queda esperando a A'
BEGIN;
CALL pr_registrar_resena(7, 6, 3::smallint,3::smallint,3::smallint,3::smallint, NULL);
COMMIT;
\echo '[B] COMMIT'
S
) &
wait
Q -c "SELECT count(*) AS calificaciones_reales, (SELECT total_calificaciones FROM restaurante WHERE id_restaurante=6) AS total_guardado, (SELECT promedio_general FROM restaurante WHERE id_restaurante=6) AS promedio_guardado, fn_promedio_restaurante(6) AS promedio_real FROM calificacion_restaurante WHERE id_restaurante=6"

echo; echo "################ C2. Mismo escenario con el trigger corregido (07_concurrencia.sql)"
Q -f "$(dirname "$0")/07_concurrencia.sql"
Q -c "DELETE FROM calificacion_restaurante WHERE id_restaurante=6" -c "UPDATE restaurante SET promedio_general=0,total_calificaciones=0 WHERE id_restaurante=6"
( Q <<'S'
\echo '[A] BEGIN; Juan califica Al Zaatar'
BEGIN;
CALL pr_registrar_resena(6, 6, 5::smallint,5::smallint,5::smallint,5::smallint, NULL);
SELECT pg_sleep(3);
\echo '[A] COMMIT'
COMMIT;
S
) &
sleep 1
( Q <<'S'
\echo '[B] María califica el MISMO restaurante: espera el bloqueo de A'
BEGIN;
CALL pr_registrar_resena(7, 6, 3::smallint,3::smallint,3::smallint,3::smallint, NULL);
COMMIT;
\echo '[B] COMMIT'
S
) &
wait
Q -c "SELECT count(*) AS calificaciones_reales, (SELECT total_calificaciones FROM restaurante WHERE id_restaurante=6) AS total_guardado, (SELECT promedio_general FROM restaurante WHERE id_restaurante=6) AS promedio_guardado, fn_promedio_restaurante(6) AS promedio_real FROM calificacion_restaurante WHERE id_restaurante=6"

echo; echo "################ C3. Carrera 'verificar y luego insertar': el mismo usuario envía su reseña dos veces a la vez"
Q -c "DELETE FROM calificacion_restaurante WHERE id_restaurante=6" -c "CALL pr_recalcular_promedios()" >/dev/null
( Q <<'S'
\echo '[A] reseña de Daniel (usuario 12) al restaurante 6'
BEGIN;
CALL pr_registrar_resena(12, 6, 4::smallint,4::smallint,4::smallint,4::smallint, NULL);
SELECT pg_sleep(2);
COMMIT;
\echo '[A] COMMIT'
S
) &
sleep 1
( Q <<'S' 2>&1
\echo '[B] (doble clic) la misma reseña de Daniel: la verificación IF EXISTS no ve a A, pero la llave única la detiene'
CALL pr_registrar_resena(12, 6, 4::smallint,4::smallint,4::smallint,4::smallint, NULL);
S
) &
wait
Q -c "SELECT count(*) AS reseñas_de_daniel FROM calificacion_restaurante WHERE id_usuario=12 AND id_restaurante=6"
Q -c "DELETE FROM calificacion_restaurante WHERE id_restaurante=6" -c "CALL pr_recalcular_promedios()"

echo; echo "################ C4. DEADLOCK: dos dueños editan dos platos en orden contrario"
( Q <<'S' 2>&1
\echo '[A] BEGIN; actualiza plato 1 y luego plato 2'
BEGIN;
UPDATE plato SET precio = precio WHERE id_plato = 1;
SELECT pg_sleep(2);
UPDATE plato SET precio = precio WHERE id_plato = 2;
COMMIT;
\echo '[A] COMMIT'
S
) &
sleep 1
( Q <<'S' 2>&1
\echo '[B] BEGIN; actualiza plato 2 y luego plato 1 (orden contrario)'
BEGIN;
UPDATE plato SET precio = precio WHERE id_plato = 2;
UPDATE plato SET precio = precio WHERE id_plato = 1;
COMMIT;
\echo '[B] COMMIT'
S
) &
wait
echo "--> PostgreSQL detecta el ciclo y aborta UNA de las dos transacciones (la otra termina). Prevención: bloquear siempre en el mismo orden (p. ej. ORDER BY id_plato FOR UPDATE)."

echo; echo "################ C5. Niveles de aislamiento: lectura no repetible"
for NIVEL in "READ COMMITTED" "REPEATABLE READ"; do
  Q -c "UPDATE restaurante SET promedio_general=4.00 WHERE id_restaurante=1"
  echo "--- Nivel $NIVEL"
  ( Q <<S
BEGIN ISOLATION LEVEL $NIVEL;
SELECT promedio_general AS "[A] primera lectura" FROM restaurante WHERE id_restaurante=1;
SELECT pg_sleep(3);
SELECT promedio_general AS "[A] segunda lectura" FROM restaurante WHERE id_restaurante=1;
COMMIT;
S
  ) &
  sleep 1
  Q -c "UPDATE restaurante SET promedio_general=1.00 WHERE id_restaurante=1" -c "SELECT 'B: cambió el promedio a 1.00 y confirmó' AS evento"
  wait
done
Q -c "CALL pr_recalcular_promedios()"
