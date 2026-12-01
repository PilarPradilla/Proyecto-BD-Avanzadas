<p align="center">
  <img src="Sabrosometro_banner.png" alt="Banner Sabrosómetro" width="100%">
</p>

<!-- # SABROSOMETRO

Plataforma web de recomendación de restaurantes basada en reseñas de los usuarios. -->

Proyecto final de Bases de Datos Avanzadas. Universidad Distrital Francisco José de Caldas, Bogotá.

![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?logo=postgresql&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java-17+-ED8B00?logo=openjdk&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?logo=thymeleaf&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-06B6D4?logo=tailwindcss&logoColor=white)

---

## Tabla de contenido

1. [Descripción del sistema](#descripción-del-sistema)
2. [Requerimientos funcionales](#requerimientos-funcionales)
3. [Modelo de datos](#modelo-de-datos)
4. [Lógica en la base de datos](#lógica-en-la-base-de-datos)
5. [Instalación y configuración](#instalación-y-configuración)
6. [Endpoints principales](#endpoints-principales)
7. [Tecnologías](#tecnologías)
8. [Estructura del repositorio](#estructura-del-repositorio)
9. [Integrantes del grupo](#integrantes-del-grupo)

---

## Descripción del sistema

Sabrosómetro permite a los comensales descubrir, calificar y comparar restaurantes según sabor, atención, ambiente y limpieza, votar para qué ocasión es ideal cada lugar y guardar favoritos. Los dueños administran su restaurante y su menú, y los administradores moderan los comentarios y suspenden usuarios.

La lógica crítica (promedios, historial de precios, suspensión de usuarios, transacciones y control de concurrencia) vive en la base de datos PostgreSQL mediante funciones, procedimientos almacenados y triggers. La aplicación Spring Boot la consume a través de una API REST y una interfaz web.

| Rol | Qué puede hacer |
|---|---|
| Cliente | Buscar y filtrar restaurantes, reseñar con 4 criterios, calificar platos, comentar, votar ocasiones, guardar favoritos y comparar restaurantes |
| Dueño | Registrar su restaurante con menú, editar horario y platos, consultar el historial de precios |
| Administrador | Moderar comentarios, suspender usuarios, gestionar ocasiones y ver reportes |

## Requerimientos funcionales

1. Registro e inicio de sesión con contraseñas cifradas (bcrypt) y control de acceso por rol.
2. Registro de reseñas con 4 criterios mediante el procedimiento `pr_registrar_resena`; el promedio del restaurante se actualiza automáticamente con un trigger.
3. Modificación de una calificación existente con `pr_modificar_calificacion_restaurante`.
4. Registro de un restaurante junto con su menú en una sola transacción (`pr_registrar_restaurante_con_menu`).
5. Búsqueda de restaurantes con filtros por nombre, tipo de comida, zona y promedio.
6. Comparación de restaurantes lado a lado.
7. Favoritos y listas por usuario.
8. Votación de la ocasión ideal de cada restaurante.
9. Historial de precios por plato, guardado automáticamente por un trigger.
10. Moderación: ocultar comentarios y suspender usuarios; un usuario suspendido no puede reseñar, comentar ni votar.
11. Panel del dueño: edición del horario (la hora de cierre debe ser posterior a la de apertura) y de los platos de su restaurante.
12. Reportes: platos más caros, platos por encima del promedio de su restaurante, usuarios más activos y favoritos por restaurante.

## Modelo de datos

El modelo tiene 10 tablas con llaves primarias, llaves foráneas y restricciones `CHECK`, `NOT NULL` y `UNIQUE`.

```mermaid
erDiagram
    USUARIO ||--o{ RESTAURANTE : "es dueño de (1:N)"
    RESTAURANTE ||--o{ PLATO : "tiene (1:N)"
    PLATO ||--o{ HISTORIAL_PRECIO_PLATO : "registra (1:N)"
    USUARIO ||--o{ HISTORIAL_PRECIO_PLATO : "modifica (1:N)"
    USUARIO ||--o{ CALIFICACION_RESTAURANTE : "escribe (1:N)"
    RESTAURANTE ||--o{ CALIFICACION_RESTAURANTE : "recibe (1:N)"
    USUARIO ||--o{ CALIFICACION_PLATO : "escribe (1:N)"
    PLATO ||--o{ CALIFICACION_PLATO : "recibe (1:N)"
    USUARIO ||--o{ COMENTARIO : "escribe (1:N)"
    RESTAURANTE ||--o{ COMENTARIO : "recibe (1:N)"
    USUARIO ||--o{ FAVORITO : "guarda (N:M con restaurante)"
    RESTAURANTE ||--o{ FAVORITO : "es guardado"
    USUARIO ||--o{ VOTO_OCASION : "emite (N:M)"
    RESTAURANTE ||--o{ VOTO_OCASION : "recibe"
    OCASION ||--o{ VOTO_OCASION : "clasifica"
```

Las relaciones muchos a muchos entre usuario y restaurante se resuelven con las tablas `favorito` y `voto_ocasion`; `voto_ocasion` conecta además con `ocasion`. El diagrama coincide con `sql/01_create.sql`.

## Lógica en la base de datos

### Funciones

| Función | Descripción |
|---|---|
| `fn_promedio_restaurante` | Promedio general de un restaurante |
| `fn_promedio_criterio` | Promedio por sabor, atención, ambiente o limpieza |
| `fn_esta_abierto` | Indica si un restaurante está abierto a una hora dada |
| `fn_top_restaurantes` | Ranking con filtros por zona, tipo y mínimo de calificaciones |
| `fn_historial_plato` | Cambios de precio de un plato |
| `fn_ficha_restaurante` | Ficha completa del restaurante en formato JSON |

### Procedimientos almacenados

| Procedimiento | Descripción |
|---|---|
| `pr_registrar_resena` | Registra una reseña completa |
| `pr_modificar_calificacion_restaurante` | Modifica una calificación existente |
| `pr_registrar_restaurante_con_menu` | Crea el restaurante y su menú en una sola operación |
| `pr_suspender_usuario` | Suspende a un usuario y oculta sus comentarios, todo o nada |
| `pr_ajustar_precios_menu` | Sube o baja todos los precios del menú un porcentaje, todo o nada |
| `pr_recalcular_promedios` | Recalcula el promedio y el total de todos los restaurantes |

### Triggers

| Trigger | Regla | Tipo | Descripción |
|---|---|---|---|
| `trg_actualizar_promedio_restaurante` | RN-13 | AFTER | Recalcula el promedio y el total del restaurante al calificar |
| `trg_usuario_no_suspendido_*` | RN-14 | BEFORE | Rechaza reseñas, comentarios y votos de usuarios suspendidos |
| `trg_historial_precio_plato` | RN-15 | AFTER | Guarda cada cambio de precio en el historial |

### Transacciones y concurrencia

- Los procedimientos transaccionales se ejecutan completos o no cambian nada (`BEGIN`, `COMMIT`, `ROLLBACK`, `SAVEPOINT`).
- Actualización perdida: dos reseñas simultáneas sobre el mismo restaurante dejaban `total_calificaciones` con una unidad menos. Se corrige bloqueando la fila del restaurante con `SELECT ... FOR UPDATE` dentro del trigger RN-13.
- Los scripts `06b_demo_transacciones.sql`, `08_demo_sustentacion.sql` y `run_concurrencia.sh` reproducen las pruebas de transacciones, concurrencia y deadlock; los resultados están en `salidas_transacciones.txt` y `salidas_concurrencia.txt`.

## Instalación y configuración

### Requisitos

- PostgreSQL 13 o superior (se probó con 16)
- JDK 17 o superior
- Maven (se incluye el wrapper `mvnw`)

### 1. Crear la base de datos

Crear una base llamada `Sabrosometro` con codificación UTF8:

```sql
CREATE DATABASE "Sabrosometro" ENCODING 'UTF8';
```

### 2. Ejecutar los scripts en orden

Sobre la base vacía, ejecutar los archivos de la carpeta `sql/` en este orden:

| Orden | Archivo | Contenido |
|---|---|---|
| 1 | `01_create.sql` | Tablas, restricciones, índices y vista |
| 2 | `02_datos.sql` | Datos de prueba |
| 3 | `03_procedimientos_triggers.sql` | Procedimientos y triggers de la Entrega 2 |
| 4 | `05_funciones.sql` | Funciones almacenadas |
| 5 | `06_transacciones.sql` | Procedimientos transaccionales |
| 6 | `07_concurrencia.sql` | Trigger RN-13 con bloqueo de fila |

Archivos adicionales: `04_pruebas.sql`, `06b_demo_transacciones.sql` y `08_demo_sustentacion.sql` (pruebas y demostraciones, se ejecutan con `psql`); `ajuste_horario.sql` solo se usa para actualizar una base creada con una versión anterior de `01_create.sql`.

### 3. Configurar la conexión

En `src/main/resources/application.properties` ajustar el puerto, el usuario y la contraseña de PostgreSQL:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/Sabrosometro
spring.datasource.username=postgres
spring.datasource.password=SU_CONTRASEÑA
```

### 4. Arrancar la API y la interfaz

Desde la raíz del proyecto:

```bash
./mvnw spring-boot:run        # Linux / macOS
mvnw.cmd spring-boot:run      # Windows
```

La API y la interfaz web quedan disponibles en `http://localhost:8080`.

### 5. Usuarios de prueba

Todos usan la contraseña `ClaveDemo123`.

| Rol | Correo |
|---|---|
| Administrador | `diana.suarez@gmail.com` |
| Dueño | `carlos.martinez@hotmail.com` |
| Cliente | `juan.ramirez@gmail.com` |

## Endpoints principales

El CRUD completo (GET, POST, PUT y DELETE) está disponible para usuarios, restaurantes, platos, comentarios, calificaciones de restaurante, calificaciones de plato y ocasiones. Los errores de negocio responden 400, un recurso inexistente 404 y una restricción violada 409.

| Método | URL | Descripción |
|---|---|---|
| POST | `/auth/registro` | Crea una cuenta nueva |
| POST | `/auth/login` | Inicia sesión |
| POST | `/auth/logout` | Cierra la sesión |
| GET | `/auth/me` | Datos del usuario con sesión activa |
| GET | `/restaurantes` | Lista los restaurantes |
| GET | `/restaurantes/{id}` | Detalle de un restaurante |
| GET | `/restaurantes/zona/{zona}` | Filtra por zona |
| GET | `/restaurantes/tipo/{tipo}` | Filtra por tipo de comida |
| GET | `/restaurantes/buscar` | Búsqueda con filtros |
| POST | `/restaurantes` | Crea un restaurante |
| PUT | `/restaurantes/{id}` | Edita un restaurante |
| DELETE | `/restaurantes/{id}` | Elimina un restaurante |
| POST | `/restaurantes-con-menu` | Registra restaurante y menú en una transacción (`CALL pr_registrar_restaurante_con_menu`) |
| POST | `/resenas` | Registra una reseña (`CALL pr_registrar_resena`; dispara los triggers RN-13 y RN-14) |
| PUT | `/resenas` | Modifica una calificación (`CALL pr_modificar_calificacion_restaurante`) |
| GET | `/resenas/restaurante/{id}` | Reseñas de un restaurante |
| POST | `/resenas/comentario` | Publica un comentario |
| GET | `/platos` | Lista los platos |
| GET | `/platos/{id}` | Detalle de un plato |
| GET | `/platos/restaurante/{id}` | Menú de un restaurante |
| POST | `/platos` | Crea un plato |
| PUT | `/platos/{id}` | Edita un plato (un cambio de precio dispara el trigger RN-15) |
| DELETE | `/platos/{id}` | Elimina un plato |
| GET | `/historial-precio/plato/{id}` | Historial de precios de un plato |
| GET, POST | `/comentario` | Lista y crea comentarios |
| GET, PUT, DELETE | `/comentario/{id}` | Consulta, edita y elimina un comentario |
| GET, POST | `/calificacion-restaurante` | Lista y crea calificaciones de restaurante |
| GET, PUT, DELETE | `/calificacion-restaurante/{id}` | Consulta, edita y elimina una calificación |
| GET, POST | `/calificacion-plato` | Lista y crea calificaciones de plato |
| GET, PUT, DELETE | `/calificacion-plato/{id}` | Consulta, edita y elimina una calificación |
| GET, POST | `/ocasion` | Lista y crea ocasiones |
| GET, PUT, DELETE | `/ocasion/{id}` | Consulta, edita y elimina una ocasión |
| POST, DELETE | `/votos-ocasion` | Vota o retira el voto de una ocasión |
| GET | `/votos-ocasion/restaurante/{id}` | Votos por ocasión de un restaurante |
| GET, POST | `/favorito` | Lista y agrega favoritos |
| PUT, DELETE | `/favorito/restaurante/{id}` | Actualiza o quita un favorito |
| GET | `/api/comparar` | Compara restaurantes |
| GET, POST | `/usuarios` | Lista y crea usuarios |
| GET, PUT, DELETE | `/usuarios/{id}` | Consulta, edita y elimina un usuario |
| PUT | `/usuarios/{id}/estado` | Activa o suspende un usuario |
| PUT | `/usuarios/{id}/contrasena` | Cambia la contraseña |
| GET | `/dueno/restaurantes` | Restaurantes del dueño con sesión |
| GET | `/dueno/restaurantes/{id}/historial` | Historial de precios de su restaurante |
| GET | `/admin/comentarios` | Comentarios para moderar |
| PATCH | `/resenas/comentario/{id}/visible` | Oculta o muestra un comentario |
| GET | `/reportes/platos-mas-caros` | Platos más caros |
| GET | `/reportes/platos-sobre-promedio` | Platos por encima del promedio de su restaurante (subconsulta en `FROM`) |
| GET | `/reportes/usuarios-mas-activos` | Usuarios con más comentarios |
| GET | `/reportes/favoritos-por-restaurante` | Cantidad de favoritos por restaurante |

## Tecnologías

- Base de datos: PostgreSQL 16, PL/pgSQL, pgcrypto (bcrypt)
- Backend: Java 17+, Spring Boot, JdbcTemplate
- Frontend: Thymeleaf, Tailwind CSS, Font Awesome

## Estructura del repositorio

```
sql/                        Scripts de la base de datos, numerados en orden de ejecución
src/main/java/              Controladores, servicios, repositorios y modelos de la API
src/main/resources/
    templates/              Páginas Thymeleaf de la interfaz
    static/                 Estilos, scripts e imágenes
```

## Integrantes del grupo

| Integrante | Rol |
|---|---|
| Juan Cardozo | Backend: API REST, servicios y repositorios |
| Juan Bedoya | Backend: API REST, servicios y repositorios |
| María del Pilar Pradilla | Diseño de la base de datos, diagrama entidad-relación, scripts SQL e interfaz (frontend) |
| Sara Nicolle Martínez Moreno | Diseño de la base de datos, diagrama entidad-relación, scripts SQL e interfaz (frontend) |
