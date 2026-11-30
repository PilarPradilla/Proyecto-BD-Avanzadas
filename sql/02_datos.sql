

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;


TRUNCATE TABLE favorito, voto_ocasion, ocasion, calificacion_plato,
               calificacion_restaurante, comentario, historial_precio_plato,
               plato, restaurante, usuario
RESTART IDENTITY CASCADE;

-- ---------------------------------------------------------------------
-- 1. USUARIO (15): 8 clientes activos, 3 duenos, 2 administradores,
--    2 clientes suspendidos
-- ---------------------------------------------------------------------
INSERT INTO usuario (nombre, correo, contrasena_hash, rol, estado, fecha_registro) VALUES
 ('Diana Carolina Suárez Beltrán', 'diana.suarez@gmail.com',        crypt('ClaveDemo123', gen_salt('bf')), 'administrador', 'activo',     CURRENT_DATE - 548),
 ('Jorge Iván Cárdenas Leal',      'jorge.cardenas@outlook.com',    crypt('ClaveDemo123', gen_salt('bf')), 'administrador', 'activo',     CURRENT_DATE - 520),
 ('Carlos Eduardo Martínez Pardo', 'carlos.martinez@hotmail.com',   crypt('ClaveDemo123', gen_salt('bf')), 'dueño',         'activo',     CURRENT_DATE - 545),
 ('Luz Marina Gutiérrez Bernal',   'luzmarina.gutierrez@gmail.com', crypt('ClaveDemo123', gen_salt('bf')), 'dueño',         'activo',     CURRENT_DATE - 540),
 ('Hernán Darío Ospina Ruiz',      'hernan.ospina@outlook.com',     crypt('ClaveDemo123', gen_salt('bf')), 'dueño',         'activo',     CURRENT_DATE - 530),
 ('Juan Pablo Ramírez Gómez',      'juan.ramirez@gmail.com',        crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 470),
 ('María Fernanda López Rojas',    'maria.lopez@hotmail.com',       crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 450),
 ('Andrés Felipe Castro Díaz',     'andres.castro@gmail.com',       crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 430),
 ('Laura Valentina Moreno Pérez',  'laura.moreno@outlook.com',      crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 400),
 ('Santiago Herrera Vargas',       'santiago.herrera@gmail.com',    crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 380),
 ('Camila Andrea Torres Núñez',    'camila.torres@hotmail.com',     crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 350),
 ('Daniel Esteban Ortiz Mejía',    'daniel.ortiz@gmail.com',        crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 330),
 ('Paula Alejandra Quintero Silva','paula.quintero@outlook.com',    crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'activo',     CURRENT_DATE - 310),
 --suspendidos, SIN calificaciones, comentarios ni votos
 ('Mauricio Salazar Peña',         'mauricio.salazar@gmail.com',    crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'suspendido', CURRENT_DATE - 420),
 ('Natalia Ríos Camargo',          'natalia.rios@hotmail.com',      crypt('ClaveDemo123', gen_salt('bf')), 'cliente',       'suspendido', CURRENT_DATE - 360);

-- ---------------------------------------------------------------------
-- 2. RESTAURANTE (10)
-- ---------------------------------------------------------------------
INSERT INTO restaurante (id_dueno, nombre, tipo_comida, direccion, zona, telefono, hora_apertura, hora_cierre)
SELECT u.id_usuario, v.nombre, v.tipo, v.direccion, v.zona, v.telefono, v.apertura::time, v.cierre::time
FROM (VALUES
  ('carlos.martinez@hotmail.com',   'Trattoria Bella Napoli',  'Italiana',        'Carrera 5 # 69-20',      'Zona G',        '601 555 0101', '12:00', '22:00'),
  ('luzmarina.gutierrez@gmail.com', 'Fogón Candelario',        'Colombiana',      'Calle 11 # 3-45',        'La Candelaria', '601 555 0102', '11:00', '21:00'),
  ('hernan.ospina@outlook.com',     'Sakura Sushi House',      'Japonesa',        'Calle 63 # 11-30',       'Chapinero',     '601 555 0103', '12:00', '23:00'),
  ('carlos.martinez@hotmail.com',   'Taquería El Mariachi',    'Mexicana',        'Carrera 6 # 119-15',     'Usaquén',       '601 555 0104', '12:00', '23:30'),
  (NULL,                            'Verde Vivo',              'Vegetariana',     'Calle 45 # 19-10',       'Teusaquillo',   '601 555 0105', '08:00', '20:00'),
  ('luzmarina.gutierrez@gmail.com', 'Mar y Sol',               'De mar',          'Avenida Calle 147 # 15-60','Cedritos',    '601 555 0106', '11:30', '21:30'),
  ('hernan.ospina@outlook.com',     'Parrilla Don Rufino',     'De carnes',       'Carrera 91 # 146-25',    'Suba',          '601 555 0107', '12:00', '23:00'),
  (NULL,                            'Burger Express',          'Comidas rápidas', 'Avenida Carrera 80 # 38-12','Kennedy',     '601 555 0108', '11:00', '23:00'),
  ('carlos.martinez@hotmail.com',   'Pan y Café La Esquina',   'Panadería/Café',  'Carrera 13 # 58-40',     'Chapinero',     '601 555 0109', '06:30', '19:00'),
  ('hernan.ospina@outlook.com',     'Al Zaatar',               'Árabe',           'Carrera 7 # 116-18',     'Usaquén',       '601 555 0110', '12:00', '22:00')
) AS v(correo_dueno, nombre, tipo, direccion, zona, telefono, apertura, cierre)
LEFT JOIN usuario u ON u.correo = v.correo_dueno;

-- ---------------------------------------------------------------------
-- 3. PLATO
-- ---------------------------------------------------------------------
INSERT INTO plato (id_restaurante, nombre, descripcion, precio)
SELECT r.id_restaurante, v.nombre, v.descripcion, v.precio
FROM (VALUES
  -- Trattoria Bella Napoli
  ('Trattoria Bella Napoli', 'Lasaña boloñesa',        'Capas de pasta fresca con ragú de res y bechamel gratinada', 46000),
  ('Trattoria Bella Napoli', 'Fettuccine Alfredo',     'Pasta con salsa cremosa de queso parmesano y mantequilla',   42000),
  ('Trattoria Bella Napoli', 'Pizza Margherita',       'Masa artesanal, tomate, mozzarella y albahaca fresca',       38000),
  ('Trattoria Bella Napoli', 'Risotto de hongos',      'Arroz arborio con champiñones y vino blanco',                48000),
  ('Trattoria Bella Napoli', 'Tiramisú',               'Postre clásico con café y mascarpone',                       19000),
  ('Trattoria Bella Napoli', 'Osso buco',              'Jarrete de res braseado con risotto a la milanesa',          72000),
  -- Fogón Candelario
  ('Fogón Candelario', 'Bandeja paisa',                'Frijoles, arroz, chicharrón, carne molida, huevo y plátano', 32000),
  ('Fogón Candelario', 'Ajiaco santafereño',           'Sopa de tres papas con pollo, mazorca, alcaparras y crema',  28000),
  ('Fogón Candelario', 'Sancocho de gallina',          'Sancocho tradicional con yuca, plátano y mazorca',           26000),
  ('Fogón Candelario', 'Lechona tolimense',            'Cerdo relleno de arroz y arveja, con arepa',                 24000),
  ('Fogón Candelario', 'Changua',                      'Sopa de leche con huevo y cilantro para el desayuno',        12000),
  -- Sakura Sushi House
  ('Sakura Sushi House', 'Roll California',            'Rollo con cangrejo, aguacate y pepino',                      34000),
  ('Sakura Sushi House', 'Nigiri de salmón (6 und)',   'Arroz sazonado con lonjas de salmón fresco',                 38000),
  ('Sakura Sushi House', 'Ramen tonkotsu',             'Caldo de cerdo, fideos, huevo marinado y cebollín',          36000),
  ('Sakura Sushi House', 'Tempura mixta',              'Camarones y vegetales apanados al estilo japonés',           32000),
  ('Sakura Sushi House', 'Sashimi mixto',              'Selección de pescados crudos de la casa',                    58000),
  ('Sakura Sushi House', 'Bento premium',              'Caja con sushi, tempura, pollo teriyaki y ensalada',         64000),
  -- Taquería El Mariachi
  ('Taquería El Mariachi', 'Tacos al pastor (3 und)',  'Cerdo marinado con piña, cilantro y cebolla',                22000),
  ('Taquería El Mariachi', 'Burrito de pollo',         'Tortilla de harina con pollo, frijoles y queso',             24000),
  ('Taquería El Mariachi', 'Quesadilla de champiñón',  'Tortilla con queso fundido y champiñones salteados',         18000),
  ('Taquería El Mariachi', 'Nachos con guacamole',     'Totopos con queso, jalapeños y guacamole',                   20000),
  ('Taquería El Mariachi', 'Enchiladas verdes',        'Tortillas rellenas de pollo con salsa de tomatillo',         26000),
  -- Verde Vivo
  ('Verde Vivo', 'Bowl de quinoa y vegetales',         'Quinoa, aguacate, garbanzos y vegetales asados',             24000),
  ('Verde Vivo', 'Hamburguesa de lentejas',            'Pan integral, medallón de lentejas y vegetales frescos',     22000),
  ('Verde Vivo', 'Curry de garbanzos',                 'Garbanzos en salsa de coco y especias con arroz basmati',    26000),
  ('Verde Vivo', 'Ensalada mediterránea',              'Hojas verdes, tomate, aceitunas y queso feta',               19000),
  ('Verde Vivo', 'Jugo verde detox',                   'Espinaca, apio, piña y jengibre',                             9000),
  -- Mar y Sol
  ('Mar y Sol', 'Cazuela de mariscos',                 'Camarones, calamar y pescado en salsa de coco',              62000),
  ('Mar y Sol', 'Langosta al ajillo',                  'Langosta del Caribe con mantequilla de ajo',                 85000),
  ('Mar y Sol', 'Ceviche de camarón',                  'Camarones en jugo de limón con cebolla morada y cilantro',   38000),
  ('Mar y Sol', 'Filete de pargo rojo',                'Pargo a la plancha con patacón y ensalada',                  54000),
  ('Mar y Sol', 'Arroz con coco y pescado',            'Arroz de coco al estilo caribeño con filete de pescado',     36000),
  -- Parrilla Don Rufino
  ('Parrilla Don Rufino', 'Tomahawk 1 kg',             'Corte con hueso para compartir, a la parrilla',              89000),
  ('Parrilla Don Rufino', 'Bife de chorizo 300 g',     'Corte jugoso con papas criollas y chimichurri',              68000),
  ('Parrilla Don Rufino', 'Costillas BBQ',             'Costillas de cerdo en salsa BBQ ahumada',                    56000),
  ('Parrilla Don Rufino', 'Churrasco',                 'Lomo fino con ensalada y papa al vapor',                     52000),
  ('Parrilla Don Rufino', 'Chorizo santarrosano',      'Chorizo artesanal con arepa y limón',                        22000),
  ('Parrilla Don Rufino', 'Morcilla',                  'Morcilla a la brasa con arepa',                              14000),
  -- Burger Express
  ('Burger Express', 'Hamburguesa sencilla',           'Carne de res, lechuga, tomate y salsa de la casa',           12000),
  ('Burger Express', 'Hamburguesa doble',              'Doble carne, queso cheddar y tocineta',                      18000),
  ('Burger Express', 'Perro caliente',                 'Salchicha, papa fosforito, queso y salsas',                  10000),
  ('Burger Express', 'Papas fritas',                   'Porción grande de papas a la francesa',                       8000),
  ('Burger Express', 'Combo nuggets',                  '10 nuggets de pollo con papas y gaseosa',                    15000),
  -- Pan y Café La Esquina
  ('Pan y Café La Esquina', 'Croissant de almendras',  'Hojaldre relleno de crema de almendras',                      8500),
  ('Pan y Café La Esquina', 'Café latte',              'Espresso con leche vaporizada, grano colombiano',             8000),
  ('Pan y Café La Esquina', 'Sándwich de pernil',      'Pan artesanal con pernil de cerdo y mostaza',                16000),
  ('Pan y Café La Esquina', 'Pan de bono (2 und)',     'Pan de queso y almidón de yuca recién horneado',              8000),
  ('Pan y Café La Esquina', 'Torta de zanahoria',      'Porción con glaseado de queso crema',                        11000),
  -- Al Zaatar
  ('Al Zaatar', 'Shawarma de cordero',                 'Cordero marinado con tahini y encurtidos en pan árabe',      34000),
  ('Al Zaatar', 'Falafel con hummus',                  'Croquetas de garbanzo con hummus y pan pita',                26000),
  ('Al Zaatar', 'Kibbeh frito',                        'Croquetas de trigo y carne con piñones',                     24000),
  ('Al Zaatar', 'Tabule',                              'Ensalada de perejil, tomate y trigo burgol',                 18000),
  ('Al Zaatar', 'Baklava (porción)',                   'Hojaldre con nueces y miel',                                 14000),
  ('Al Zaatar', 'Mixto árabe para dos',                'Kebab, kafta, hummus, tabule y arroz con fideos',            78000)
) AS v(restaurante, nombre, descripcion, precio)
JOIN restaurante r ON r.nombre = v.restaurante;

-- ---------------------------------------------------------------------
-- 4. CALIFICACION_RESTAURANTE (31)
-- ---------------------------------------------------------------------
INSERT INTO calificacion_restaurante (id_usuario, id_restaurante, fecha, sabor, atencion_cliente, ambiente, limpieza)
SELECT u.id_usuario, r.id_restaurante, CURRENT_DATE - v.dias, v.sabor, v.atencion, v.ambiente, v.limpieza
FROM (VALUES
  -- correo,                       restaurante,              días, sabor, atención, ambiente, limpieza
  ('juan.ramirez@gmail.com',      'Trattoria Bella Napoli', 250, 5, 4, 5, 5),
  ('maria.lopez@hotmail.com',     'Trattoria Bella Napoli', 200, 4, 4, 5, 4),
  ('andres.castro@gmail.com',     'Trattoria Bella Napoli', 120, 5, 5, 4, 5),
  ('santiago.herrera@gmail.com',  'Trattoria Bella Napoli',  40, 4, 3, 5, 4),

  ('juan.ramirez@gmail.com',      'Fogón Candelario',       280, 5, 5, 4, 4),
  ('laura.moreno@outlook.com',    'Fogón Candelario',       210, 4, 4, 3, 4),
  ('camila.torres@hotmail.com',   'Fogón Candelario',       150, 5, 4, 4, 3),
  ('daniel.ortiz@gmail.com',      'Fogón Candelario',        20, 4, 5, 4, 4),

  ('maria.lopez@hotmail.com',     'Sakura Sushi House',     260, 4, 3, 4, 5),
  ('andres.castro@gmail.com',     'Sakura Sushi House',     190, 3, 3, 4, 4),
  ('santiago.herrera@gmail.com',  'Sakura Sushi House',      90, 4, 4, 5, 5),
  ('paula.quintero@outlook.com',  'Sakura Sushi House',      15, 5, 4, 4, 5),

  ('juan.ramirez@gmail.com',      'Taquería El Mariachi',   240, 4, 4, 5, 3),
  ('laura.moreno@outlook.com',    'Taquería El Mariachi',   170, 5, 5, 5, 4),
  ('camila.torres@hotmail.com',   'Taquería El Mariachi',   100, 4, 3, 4, 3),
  ('paula.quintero@outlook.com',  'Taquería El Mariachi',    30, 5, 4, 5, 4),

  ('maria.lopez@hotmail.com',     'Verde Vivo',             230, 4, 5, 5, 5),
  ('daniel.ortiz@gmail.com',      'Verde Vivo',             130, 4, 4, 4, 5),
  ('paula.quintero@outlook.com',  'Verde Vivo',              60, 3, 4, 4, 5),

  ('andres.castro@gmail.com',     'Mar y Sol',              270, 3, 2, 3, 3),
  ('santiago.herrera@gmail.com',  'Mar y Sol',              180, 4, 3, 4, 4),
  ('camila.torres@hotmail.com',   'Mar y Sol',              110, 3, 3, 4, 3),
  ('daniel.ortiz@gmail.com',      'Mar y Sol',               10, 2, 3, 3, 2),

  ('juan.ramirez@gmail.com',      'Parrilla Don Rufino',    220, 5, 3, 4, 3),
  ('laura.moreno@outlook.com',    'Parrilla Don Rufino',    160, 4, 4, 4, 4),
  ('santiago.herrera@gmail.com',  'Parrilla Don Rufino',     80, 5, 4, 5, 4),
  ('daniel.ortiz@gmail.com',      'Parrilla Don Rufino',     45, 4, 3, 4, 3),
  ('maria.lopez@hotmail.com',     'Parrilla Don Rufino',      5, 5, 4, 5, 4),

  ('andres.castro@gmail.com',     'Pan y Café La Esquina',  140, 4, 5, 5, 5),
  ('laura.moreno@outlook.com',    'Pan y Café La Esquina',   70, 5, 5, 4, 5),
  ('camila.torres@hotmail.com',   'Pan y Café La Esquina',   25, 4, 4, 4, 4)
) AS v(correo, restaurante, dias, sabor, atencion, ambiente, limpieza)
JOIN usuario     u ON u.correo = v.correo
JOIN restaurante r ON r.nombre = v.restaurante;

-- ---------------------------------------------------------------------
-- 5. CALIFICACION_PLATO (22) 
-- ---------------------------------------------------------------------
INSERT INTO calificacion_plato (id_usuario, id_plato, fecha, puntuacion, comentario)
SELECT u.id_usuario, p.id_plato, CURRENT_DATE - v.dias, v.puntuacion, v.comentario
FROM (VALUES
  ('juan.ramirez@gmail.com',     'Trattoria Bella Napoli', 'Lasaña boloñesa',           245, 5, 'Deliciosa, la salsa se nota casera'),
  ('maria.lopez@hotmail.com',    'Trattoria Bella Napoli', 'Pizza Margherita',          195, 4, NULL),
  ('andres.castro@gmail.com',    'Trattoria Bella Napoli', 'Tiramisú',                  115, 5, 'El mejor postre que he probado'),
  ('juan.ramirez@gmail.com',     'Fogón Candelario',       'Bandeja paisa',             275, 5, 'Porción generosa y sabor tradicional'),
  ('laura.moreno@outlook.com',   'Fogón Candelario',       'Ajiaco santafereño',        205, 4, NULL),
  ('camila.torres@hotmail.com',  'Fogón Candelario',       'Sancocho de gallina',       145, 5, NULL),
  ('maria.lopez@hotmail.com',    'Sakura Sushi House',     'Ramen tonkotsu',            255, 4, 'Caldo intenso y fideos al punto'),
  ('santiago.herrera@gmail.com', 'Sakura Sushi House',     'Sashimi mixto',              85, 5, 'Pescado muy fresco'),
  ('andres.castro@gmail.com',    'Sakura Sushi House',     'Tempura mixta',             185, 3, 'Un poco aceitosa'),
  ('laura.moreno@outlook.com',   'Taquería El Mariachi',   'Tacos al pastor (3 und)',   165, 5, '¡Auténticos! La piña le da el toque'),
  ('paula.quintero@outlook.com', 'Taquería El Mariachi',   'Burrito de pollo',           28, 4, NULL),
  ('camila.torres@hotmail.com',  'Taquería El Mariachi',   'Nachos con guacamole',       95, 3, 'Les faltó queso'),
  ('daniel.ortiz@gmail.com',     'Verde Vivo',             'Bowl de quinoa y vegetales', 125, 4, NULL),
  ('paula.quintero@outlook.com', 'Verde Vivo',             'Curry de garbanzos',          55, 5, 'Sabroso y muy contundente'),
  ('santiago.herrera@gmail.com', 'Mar y Sol',              'Cazuela de mariscos',       175, 3, 'Algo salada'),
  ('daniel.ortiz@gmail.com',     'Mar y Sol',              'Langosta al ajillo',          9, 2, 'Muy costosa para lo que ofrece'),
  ('andres.castro@gmail.com',    'Mar y Sol',              'Ceviche de camarón',        265, 4, NULL),
  ('juan.ramirez@gmail.com',     'Parrilla Don Rufino',    'Tomahawk 1 kg',             215, 5, 'Jugoso y en su punto, ideal para compartir'),
  ('laura.moreno@outlook.com',   'Parrilla Don Rufino',    'Costillas BBQ',             155, 4, NULL),
  ('daniel.ortiz@gmail.com',     'Parrilla Don Rufino',    'Churrasco',                  42, 3, 'Estaba un poco duro'),
  ('andres.castro@gmail.com',    'Pan y Café La Esquina',  'Croissant de almendras',    135, 5, 'Crujiente y recién horneado'),
  ('camila.torres@hotmail.com',  'Pan y Café La Esquina',  'Café latte',                 22, 4, NULL)
) AS v(correo, restaurante, plato, dias, puntuacion, comentario)
JOIN usuario     u ON u.correo = v.correo
JOIN restaurante r ON r.nombre = v.restaurante
JOIN plato       p ON p.id_restaurante = r.id_restaurante AND p.nombre = v.plato;

-- ---------------------------------------------------------------------
-- 6. COMENTARIO (21): 18 visibles, 3 ocultos 
-- ---------------------------------------------------------------------
INSERT INTO comentario (id_usuario, id_restaurante, texto, fecha, visible)
SELECT u.id_usuario, r.id_restaurante, v.texto, now() - v.dias * INTERVAL '1 day', v.visible
FROM (VALUES
  ('juan.ramirez@gmail.com',     'Trattoria Bella Napoli', 'Excelente pasta y muy buen servicio. Volveré con mi familia.', 249, true),
  ('maria.lopez@hotmail.com',    'Trattoria Bella Napoli', 'La pizza estuvo buena, pero tardaron 40 minutos en traerla a la mesa.', 199, true),
  ('andres.castro@gmail.com',    'Trattoria Bella Napoli', 'Ambiente acogedor, ideal para una cena romántica. ¡Recomendado!', 119, true),
  ('juan.ramirez@gmail.com',     'Fogón Candelario',       'El ajiaco más rico del centro de Bogotá, con aguacate, alcaparras y crema de leche.', 279, true),
  ('laura.moreno@outlook.com',   'Fogón Candelario',       'Porciones grandes y precios justos. Eso sí, el local es pequeño y se llena.', 209, true),
  ('camila.torres@hotmail.com',  'Fogón Candelario',       'Súper sazón, ¡qué delicia la lechona! El sancocho me recordó al de mi abuela.', 149, true),
  ('maria.lopez@hotmail.com',    'Sakura Sushi House',     'El ramen es espectacular, aunque el local se llena rápido los fines de semana y conviene reservar con anticipación para no esperar más de media hora en la entrada.', 259, true),
  ('santiago.herrera@gmail.com', 'Sakura Sushi House',     'Sushi fresco. El servicio fue un poco lento.', 89, true),
  ('paula.quintero@outlook.com', 'Sakura Sushi House',     'Pésimo, nunca vuelvo. ¡Estafadores! Visiten mi página para ofertas increíbles.', 14, false),
  ('laura.moreno@outlook.com',   'Taquería El Mariachi',   'Los tacos al pastor son los mejores que he probado en la ciudad.', 169, true),
  ('camila.torres@hotmail.com',  'Taquería El Mariachi',   'Picante al nivel perfecto; la margarita, de otro mundo.', 99, true),
  ('juan.ramirez@gmail.com',     'Taquería El Mariachi',   'Texto con lenguaje inapropiado dirigido al personal del restaurante.', 239, false),
  ('maria.lopez@hotmail.com',    'Verde Vivo',             'Opciones veganas deliciosas y muy bien presentadas.', 229, true),
  ('daniel.ortiz@gmail.com',     'Verde Vivo',             'Muy saludable, aunque los jugos podrían ser más grandes. ¿Habrá porción doble?', 129, true),
  ('andres.castro@gmail.com',    'Mar y Sol',              'La cazuela llegó fría y el mesero fue grosero.', 269, true),
  ('daniel.ortiz@gmail.com',     'Mar y Sol',              'Precios muy altos para la calidad. No lo recomiendo.', 9, true),
  ('santiago.herrera@gmail.com', 'Mar y Sol',              'Publicación repetida con promociones ajenas al restaurante: https://ofertas-falsas.example', 179, false),
  ('juan.ramirez@gmail.com',     'Parrilla Don Rufino',    'El tomahawk es una delicia, la carne es de primera. ¡Qué parrilla!', 219, true),
  ('santiago.herrera@gmail.com', 'Parrilla Don Rufino',    'Buen ambiente para ir con amigos; el chimichurri casero es un acierto.', 79, true),
  ('andres.castro@gmail.com',    'Pan y Café La Esquina',  'Café con aroma increíble y pan de bono calientico, ¡ideal para el desayuno!', 139, true),
  ('laura.moreno@outlook.com',   'Pan y Café La Esquina',  'Los croissants son una maravilla. Atención amable y rápida.', 69, true)
) AS v(correo, restaurante, texto, dias, visible)
JOIN usuario     u ON u.correo = v.correo
JOIN restaurante r ON r.nombre = v.restaurante;

-- ---------------------------------------------------------------------
-- 7. OCASION (7)
-- ---------------------------------------------------------------------
INSERT INTO ocasion (nombre) VALUES
 ('primera cita'), ('cena familiar'), ('negocios'), ('amigos'), ('solo'), ('celebración'), ('desayuno');

-- ---------------------------------------------------------------------
-- 8. VOTO_OCASION (33) 
-- ---------------------------------------------------------------------
INSERT INTO voto_ocasion (id_usuario, id_restaurante, id_ocasion, fecha)
SELECT u.id_usuario, r.id_restaurante, o.id_ocasion, now() - v.dias * INTERVAL '1 day'
FROM (VALUES
  ('juan.ramirez@gmail.com',     'Trattoria Bella Napoli', 'primera cita',  248),
  ('maria.lopez@hotmail.com',    'Trattoria Bella Napoli', 'primera cita',  198),
  ('andres.castro@gmail.com',    'Trattoria Bella Napoli', 'primera cita',  118),
  ('santiago.herrera@gmail.com', 'Trattoria Bella Napoli', 'cena familiar',   38),
  ('juan.ramirez@gmail.com',     'Trattoria Bella Napoli', 'celebración',    247),
  ('maria.lopez@hotmail.com',    'Trattoria Bella Napoli', 'cena familiar',  197),

  ('juan.ramirez@gmail.com',     'Fogón Candelario',       'cena familiar',  278),
  ('laura.moreno@outlook.com',   'Fogón Candelario',       'cena familiar',  208),
  ('camila.torres@hotmail.com',  'Fogón Candelario',       'cena familiar',  148),
  ('daniel.ortiz@gmail.com',     'Fogón Candelario',       'amigos',          18),

  ('maria.lopez@hotmail.com',    'Sakura Sushi House',     'negocios',       258),
  ('andres.castro@gmail.com',    'Sakura Sushi House',     'negocios',       188),
  ('santiago.herrera@gmail.com', 'Sakura Sushi House',     'amigos',          88),
  ('paula.quintero@outlook.com', 'Sakura Sushi House',     'celebración',     13),
  ('santiago.herrera@gmail.com', 'Sakura Sushi House',     'negocios',        87),

  ('laura.moreno@outlook.com',   'Taquería El Mariachi',   'amigos',         168),
  ('camila.torres@hotmail.com',  'Taquería El Mariachi',   'amigos',          98),
  ('paula.quintero@outlook.com', 'Taquería El Mariachi',   'amigos',          28),
  ('juan.ramirez@gmail.com',     'Taquería El Mariachi',   'celebración',    238),

  ('maria.lopez@hotmail.com',    'Verde Vivo',             'solo',           228),
  ('daniel.ortiz@gmail.com',     'Verde Vivo',             'solo',           128),
  ('paula.quintero@outlook.com', 'Verde Vivo',             'solo',            58),

  ('andres.castro@gmail.com',    'Mar y Sol',              'negocios',       268),
  ('santiago.herrera@gmail.com', 'Mar y Sol',              'celebración',    178),
  ('daniel.ortiz@gmail.com',     'Mar y Sol',              'cena familiar',    8),

  ('juan.ramirez@gmail.com',     'Parrilla Don Rufino',    'amigos',         218),
  ('laura.moreno@outlook.com',   'Parrilla Don Rufino',    'celebración',    158),
  ('santiago.herrera@gmail.com', 'Parrilla Don Rufino',    'amigos',          78),
  ('daniel.ortiz@gmail.com',     'Parrilla Don Rufino',    'negocios',        43),
  ('maria.lopez@hotmail.com',    'Parrilla Don Rufino',    'celebración',      4),

  ('andres.castro@gmail.com',    'Pan y Café La Esquina',  'desayuno',       138),
  ('laura.moreno@outlook.com',   'Pan y Café La Esquina',  'desayuno',        68),
  ('camila.torres@hotmail.com',  'Pan y Café La Esquina',  'solo',            24)
) AS v(correo, restaurante, ocasion, dias)
JOIN usuario     u ON u.correo = v.correo
JOIN restaurante r ON r.nombre = v.restaurante
JOIN ocasion     o ON o.nombre = v.ocasion;

-- ---------------------------------------------------------------------
-- 8b. FAVORITO (26) 
-- ---------------------------------------------------------------------
INSERT INTO favorito (id_usuario, id_restaurante, tipo_lista, fecha)
SELECT u.id_usuario, r.id_restaurante, v.tipo_lista, now() - v.dias * INTERVAL '1 day'
FROM (VALUES
  ('juan.ramirez@gmail.com',     'Trattoria Bella Napoli', 'favorito',    245),
  ('juan.ramirez@gmail.com',     'Fogón Candelario',       'favorito',    270),
  ('juan.ramirez@gmail.com',     'Taquería El Mariachi',   'favorito',    235),
  ('juan.ramirez@gmail.com',     'Parrilla Don Rufino',    'favorito',    210),
  ('juan.ramirez@gmail.com',     'Sakura Sushi House',     'por_visitar', 280),

  ('maria.lopez@hotmail.com',    'Trattoria Bella Napoli', 'favorito',    190),
  ('maria.lopez@hotmail.com',    'Sakura Sushi House',     'favorito',    250),
  ('maria.lopez@hotmail.com',    'Verde Vivo',             'favorito',    225),
  ('maria.lopez@hotmail.com',    'Parrilla Don Rufino',    'por_visitar',  60),

  ('andres.castro@gmail.com',    'Trattoria Bella Napoli', 'favorito',    110),
  ('andres.castro@gmail.com',    'Pan y Café La Esquina',  'favorito',    130),
  ('andres.castro@gmail.com',    'Sakura Sushi House',     'por_visitar', 180),

  ('laura.moreno@outlook.com',   'Fogón Candelario',       'favorito',    200),
  ('laura.moreno@outlook.com',   'Taquería El Mariachi',   'favorito',    160),
  ('laura.moreno@outlook.com',   'Parrilla Don Rufino',    'favorito',    150),
  ('laura.moreno@outlook.com',   'Pan y Café La Esquina',  'favorito',     65),

  ('santiago.herrera@gmail.com', 'Sakura Sushi House',     'favorito',     85),
  ('santiago.herrera@gmail.com', 'Parrilla Don Rufino',    'favorito',     75),
  ('santiago.herrera@gmail.com', 'Mar y Sol',              'por_visitar', 175),

  ('camila.torres@hotmail.com',  'Fogón Candelario',       'favorito',    140),
  ('camila.torres@hotmail.com',  'Taquería El Mariachi',   'por_visitar',  95),
  ('camila.torres@hotmail.com',  'Pan y Café La Esquina',  'por_visitar',  20),

  ('daniel.ortiz@gmail.com',     'Verde Vivo',             'favorito',    120),
  ('daniel.ortiz@gmail.com',     'Parrilla Don Rufino',    'favorito',     40),

  ('paula.quintero@outlook.com', 'Taquería El Mariachi',   'favorito',     25),
  ('paula.quintero@outlook.com', 'Verde Vivo',             'por_visitar',  50)
) AS v(correo, restaurante, tipo_lista, dias)
JOIN usuario     u ON u.correo = v.correo
JOIN restaurante r ON r.nombre = v.restaurante;

-- ---------------------------------------------------------------------
-- 9. CAMBIOS DE PRECIO 
-- ---------------------------------------------------------------------
UPDATE plato SET precio = 48000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'carlos.martinez@hotmail.com')
 WHERE nombre = 'Lasaña boloñesa'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Trattoria Bella Napoli');

UPDATE plato SET precio = 35000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'luzmarina.gutierrez@gmail.com')
 WHERE nombre = 'Bandeja paisa'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Fogón Candelario');

UPDATE plato SET precio = 72000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'hernan.ospina@outlook.com')
 WHERE nombre = 'Bife de chorizo 300 g'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Parrilla Don Rufino');

UPDATE plato SET precio = 19000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'diana.suarez@gmail.com')   -- admin (Burger Express no tiene dueño)
 WHERE nombre = 'Hamburguesa doble'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Burger Express');

UPDATE plato SET precio = 62000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'hernan.ospina@outlook.com')
 WHERE nombre = 'Sashimi mixto'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Sakura Sushi House');

UPDATE plato SET precio = 26000,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'carlos.martinez@hotmail.com')
 WHERE nombre = 'Burrito de pollo'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Taquería El Mariachi');

UPDATE plato SET precio = 8500,
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'carlos.martinez@hotmail.com')
 WHERE nombre = 'Café latte'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Pan y Café La Esquina');

UPDATE plato SET precio = 50000,                                                                          -- segundo cambio de la Lasaña
       id_usuario_modifico = (SELECT id_usuario FROM usuario WHERE correo = 'jorge.cardenas@outlook.com')
 WHERE nombre = 'Lasaña boloñesa'
   AND id_restaurante = (SELECT id_restaurante FROM restaurante WHERE nombre = 'Trattoria Bella Napoli');


WITH ordenado AS (
  SELECT id_historial,
         ROW_NUMBER() OVER (ORDER BY id_historial) AS rn,
         COUNT(*)     OVER ()                      AS n
    FROM historial_precio_plato
)
UPDATE historial_precio_plato h
   SET fecha = now() - ((o.n - o.rn + 1) * 40) * INTERVAL '1 day'
  FROM ordenado o
 WHERE h.id_historial = o.id_historial;

COMMIT;

-- =====================================================================
-- PRUEBA RN-14: un usuario suspendido NO debe poder comentar.
-- El subbloque deshace el INSERT en cualquier caso (no deja datos residuales).
-- =====================================================================
DO $$
BEGIN
  BEGIN
    INSERT INTO comentario (id_usuario, id_restaurante, texto)
    SELECT u.id_usuario, r.id_restaurante, 'Prueba de usuario suspendido'
      FROM usuario u, restaurante r
     WHERE u.correo = 'mauricio.salazar@gmail.com' AND r.nombre = 'Verde Vivo';
    RAISE EXCEPTION 'SEED_RN14_SIN_RECHAZO';
  EXCEPTION WHEN OTHERS THEN
    IF SQLERRM = 'SEED_RN14_SIN_RECHAZO' THEN
      RAISE NOTICE 'RN-14 NO se aplicó: ¿está creado el trigger de 03_procedimientos_triggers.sql?';
    ELSE
      RAISE NOTICE 'RN-14 OK, el trigger rechazó el INSERT: %', SQLERRM;
    END IF;
  END;
END $$;


