-- Precios de El Corte Inglés (supermercado online) para los 20 productos del estudio.
-- Consulta: 17 de noviembre de 2026, en elcorteingles.es/supermercado. El precio online es
-- el mismo en toda España; se guarda con el código postal 41010 para compararlo con los demás.
--
-- Productos SIN precio, porque El Corte Inglés no los vende en el mismo formato:
--   · Puleva Omega 3: solo brik suelto de 1 L, no el pack de 6.
--   · Coca-Cola 2 L: solo en packs de 2, 4 o 6 botellas (la botella suelta es sin cafeína).
--   · Mayonesa Ybarra 500 ml: solo 400 ml y 450 ml.
--   · Pringles Original 165 g: solo 70 g y 185 g.
-- Así la comparación los muestra en «productos sin precio» en lugar de usar otro formato.
--
-- Condiciones anotadas al consultar:
--   · El Águila sin filtrar: lata de 33 cl (en Mercadona y DIA es botellín de 33 cl; mismo contenido).
--   · Anís La Castellana: precio de oferta (antes 9,68 €).
--   · Font Vella 1,5 L: se vende en múltiplos de 6 botellas; se guarda el precio por botella.
--
-- Orden de ejecución: schema.sql → 01 → 02 → 03 → este script. Se puede repetir sin duplicar datos.

USE supermercado_inteligente;

START TRANSACTION;

INSERT IGNORE INTO tienda (nombre) VALUES ('El Corte Inglés');

DROP TEMPORARY TABLE IF EXISTS carga_precio_eci;
CREATE TEMPORARY TABLE carga_precio_eci (
    nombre         VARCHAR(150) NOT NULL,
    marca          VARCHAR(100) NOT NULL,
    precio         DECIMAL(8,2) NOT NULL,
    fuente_url     VARCHAR(500) NOT NULL
);

INSERT INTO carga_precio_eci (nombre, marca, precio, fuente_url) VALUES
    ('Crema de cacao con avellanas original', 'Nocilla', 4.09, 'https://www.elcorteingles.es/supermercado/B001020647800703-nocilla-crema-de-cacao-y-avellanas-original-sin-gluten-y-sin-aceite-de-palma-vaso-360-g/'),
    ('Café molido natural', 'Saimaza', 6.15, 'https://www.elcorteingles.es/supermercado/B001020603900224-saimaza-cafe-molido-natural-paquete-250-g/'),
    ('Chocolate puro con almendras enteras', 'Valor', 4.95, 'https://www.elcorteingles.es/supermercado/B001020643000464-valor-chocolate-puro-con-almendras-mediterraneas-enteras-sin-gluten-tableta-250-g/'),
    ('Surtido de bombones Caja Roja', 'Nestlé', 6.95, 'https://www.elcorteingles.es/supermercado/B001020602400192-nestle-caja-roja-bombones-surtidos-estuche-198-g/'),
    ('Cerveza especial', 'Estrella Galicia', 7.89, 'https://www.elcorteingles.es/supermercado/B001018602201552-estrella-galicia-cerveza-rubia-especial-pack-12-botellas-25-cl/'),
    ('Crema de galleta caramelizada Biscoff', 'Lotus', 3.95, 'https://www.elcorteingles.es/supermercado/B001020647801297-lotus-biscoff-crema-para-untar-de-galleta-tarro-400-g/'),
    ('Enjuague bucal Cuidado Total', 'Listerine', 5.15, 'https://www.elcorteingles.es/supermercado/0110155752500011-listerine-enjuague-bucal-cuidado-total-menta-frasco-500-ml/'),
    ('Bombones de chocolate con leche Lindor', 'Lindt', 9.99, 'https://www.elcorteingles.es/supermercado/B001020602600320-lindt-lindor-bombones-de-chocolate-con-leche-estuche-200-g/'),
    ('Cerveza sin filtrar', 'El Águila', 0.85, 'https://www.elcorteingles.es/supermercado/B001018600302154-el-aguila-cerveza-rubia-sin-filtrar-lata-33-cl/'),
    ('Whisky escocés', 'J&B', 11.79, 'https://www.elcorteingles.es/supermercado/B001018721000158-j-and-b-rare-whisky-escoces-botella-70-cl/'),
    ('Vino tinto reserva DO Rioja', 'Coto de Imaz', 8.85, 'https://www.elcorteingles.es/supermercado/0110118782301271-coto-de-imaz-vino-tinto-reserva-doca-rioja-botella-75-cl/'),
    ('Licor de anís dulce', 'La Castellana', 7.75, 'https://www.elcorteingles.es/supermercado/B001018775400460-castellana-anis-dulce-botella-70-cl/'),
    ('Agua mineral natural', 'Font Vella', 0.77, 'https://www.elcorteingles.es/supermercado/B001018630000745-font-vella-agua-mineral-natural-botella-15-l/'),
    ('Refresco de té sabor limón', 'Fuze Tea', 1.95, 'https://www.elcorteingles.es/supermercado/B001018614001990-fuze-tea-refresco-de-te-limon-sabor-original-botella-15-l/'),
    ('Ron añejo', 'Barceló', 15.15, 'https://www.elcorteingles.es/supermercado/B001018733300299-barcelo-ron-anejo-dominicano-botella-70-cl/'),
    ('Whisky escocés Red Label', 'Johnnie Walker', 16.49, 'https://www.elcorteingles.es/supermercado/B001018721000133-johnnie-walker-red-label-whisky-escoces-botella-70-cl/');

-- Se busca el id del producto por nombre y marca, y el de la tienda por su nombre.
-- Si el precio ya existe (mismo producto, tienda, fecha y código postal), se actualiza.
INSERT INTO precio_producto (producto_id, tienda_id, precio, fecha_consulta, codigo_postal, fuente_url)
SELECT p.id, t.id, c.precio, '2026-11-17', '41010', c.fuente_url
FROM carga_precio_eci c
JOIN producto p ON p.nombre = c.nombre AND p.marca = c.marca
JOIN tienda t ON t.nombre = 'El Corte Inglés'
ON DUPLICATE KEY UPDATE
    precio = c.precio,
    fuente_url = c.fuente_url;

COMMIT;
