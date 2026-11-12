-- Carga de los 20 productos del estudio de precios (Mercadona y DIA, Sevilla 41010).
-- Fuente de datos: Productos_Mercadona_DIA.xlsx (consultas del 6 y 7 de noviembre de 2026).
-- Imágenes y EAN: Open Food Facts / Open Beauty Facts (licencia CC BY-SA).
--   Excepción: la foto del anís La Castellana es de la tienda online de Mercadona.
--   El EAN solo se rellena cuando el formato de Open Food Facts coincide exactamente
--   con el del Excel; en packs o formatos dudosos se deja NULL.
--
-- Orden de ejecución: schema.sql → 01_tiendas_y_precios.sql → 02_imagen_producto.sql → este script.
--
-- Se puede ejecutar varias veces: no duplica productos ni precios.
--   · Un producto ya existente (mismo nombre y marca) no se vuelve a crear.
--   · Un precio ya existente (mismo producto, tienda, fecha y código postal) se actualiza.

USE supermercado_inteligente;

-- MySQL Workbench activa por defecto el «safe update mode», que bloquea los UPDATE
-- sin una clave en el WHERE (como el UPDATE ... JOIN del paso 4). Se desactiva solo
-- para esta conexión y se vuelve a activar al final.
SET SQL_SAFE_UPDATES = 0;

START TRANSACTION;

-- 1. Supermercados (si ya existen, no hace nada gracias al UNIQUE de nombre).
INSERT IGNORE INTO tienda (nombre) VALUES ('Mercadona'), ('DIA');

-- 2. Tabla temporal con los productos. Solo existe durante esta conexión.
DROP TEMPORARY TABLE IF EXISTS carga_producto;
CREATE TEMPORARY TABLE carga_producto (
    nombre        VARCHAR(150) NOT NULL,
    marca         VARCHAR(100) NOT NULL,
    contenido     DECIMAL(10,3) NOT NULL,
    unidad_medida VARCHAR(10) NOT NULL,
    unidades_pack INT NOT NULL,
    ean           VARCHAR(13) NULL,
    imagen_url    VARCHAR(500) NULL
);

INSERT INTO carga_producto (nombre, marca, contenido, unidad_medida, unidades_pack, ean, imagen_url) VALUES
    ('Crema de cacao con avellanas original', 'Nocilla', 360, 'g', 1, '8410014477743', 'https://images.openfoodfacts.org/images/products/841/001/447/7743/front_es.35.400.jpg'),
    ('Café molido natural', 'Saimaza', 250, 'g', 1, '8711000527474', 'https://images.openfoodfacts.org/images/products/871/100/052/7474/front_es.25.400.jpg'),
    ('Chocolate puro con almendras enteras', 'Valor', 250, 'g', 1, '8410109000085', 'https://images.openfoodfacts.org/images/products/841/010/900/0085/front_es.91.400.jpg'),
    ('Surtido de bombones Caja Roja', 'Nestlé', 198, 'g', 1, '8445291083974', 'https://images.openfoodfacts.org/images/products/844/529/108/3974/front_es.69.400.jpg'),
    ('Cerveza especial', 'Estrella Galicia', 250, 'ml', 12, NULL, 'https://images.openfoodfacts.org/images/products/841/259/800/1765/front_es.20.400.jpg'),
    ('Bebida láctea desnatada Omega 3', 'Puleva', 1000, 'ml', 6, NULL, 'https://images.openfoodfacts.org/images/products/841/170/001/1111/front_es.88.400.jpg'),
    ('Crema de galleta caramelizada Biscoff', 'Lotus', 400, 'g', 1, '5410126116953', 'https://images.openfoodfacts.org/images/products/541/012/611/6953/front_es.103.400.jpg'),
    ('Enjuague bucal Cuidado Total', 'Listerine', 500, 'ml', 1, '3574661648019', 'https://images.openbeautyfacts.org/images/products/357/466/164/8019/front_es.14.400.jpg'),
    ('Bombones de chocolate con leche Lindor', 'Lindt', 200, 'g', 1, NULL, 'https://images.openfoodfacts.org/images/products/800/334/009/8609/front_es.28.400.jpg'),
    ('Cerveza sin filtrar', 'El Águila', 330, 'ml', 1, NULL, 'https://images.openfoodfacts.org/images/products/841/059/011/1086/front_es.20.400.jpg'),
    ('Whisky escocés', 'J&B', 700, 'ml', 1, NULL, 'https://images.openfoodfacts.org/images/products/501/010/380/0945/front_es.3.400.jpg'),
    ('Vino tinto reserva DO Rioja', 'Coto de Imaz', 750, 'ml', 1, '8410537050126', 'https://images.openfoodfacts.org/images/products/841/053/705/0126/front_es.35.400.jpg'),
    ('Licor de anís dulce', 'La Castellana', 700, 'ml', 1, NULL, 'https://prod-mercadona.imgix.net/images/e9a19a6e0253c2b12044399d1de198a0.jpg?fit=crop&h=600&w=600'),
    ('Refresco de cola', 'Coca-Cola', 2000, 'ml', 1, '5449000009067', 'https://images.openfoodfacts.org/images/products/544/900/000/9067/front_es.222.400.jpg'),
    ('Mayonesa', 'Ybarra', 500, 'ml', 1, '8410086311501', 'https://images.openfoodfacts.org/images/products/841/008/631/1501/front_es.43.400.jpg'),
    ('Agua mineral natural', 'Font Vella', 1500, 'ml', 1, '8410055150018', 'https://images.openfoodfacts.org/images/products/841/005/515/0018/front_es.58.400.jpg'),
    ('Refresco de té sabor limón', 'Fuze Tea', 1500, 'ml', 1, '5449000330086', 'https://images.openfoodfacts.org/images/products/544/900/033/0086/front_es.12.400.jpg'),
    ('Aperitivo de patata original', 'Pringles', 165, 'g', 1, '5410076068067', 'https://images.openfoodfacts.org/images/products/541/007/606/8067/front_en.20.400.jpg'),
    ('Ron añejo', 'Barceló', 700, 'ml', 1, NULL, 'https://images.openfoodfacts.org/images/products/841/164/001/1073/front_es.3.400.jpg'),
    ('Whisky escocés Red Label', 'Johnnie Walker', 700, 'ml', 1, '5000267014203', 'https://images.openfoodfacts.org/images/products/500/026/701/4203/front_es.59.400.jpg');

-- 3. Crear los productos que todavía no existen.
INSERT INTO producto (nombre, marca, contenido, unidad_medida, unidades_pack, ean, imagen_url)
SELECT c.nombre, c.marca, c.contenido, c.unidad_medida, c.unidades_pack, c.ean, c.imagen_url
FROM carga_producto c
WHERE NOT EXISTS (
    SELECT 1 FROM producto p WHERE p.nombre = c.nombre AND p.marca = c.marca
);

-- 4. Completar imagen y EAN de los que ya existían (por ejemplo, la Nocilla).
UPDATE producto p
JOIN carga_producto c ON c.nombre = p.nombre AND c.marca = p.marca
SET p.imagen_url = c.imagen_url,
    p.ean = COALESCE(p.ean, c.ean);

-- 5. Tabla temporal con los precios observados.
DROP TEMPORARY TABLE IF EXISTS carga_precio;
CREATE TEMPORARY TABLE carga_precio (
    nombre         VARCHAR(150) NOT NULL,
    marca          VARCHAR(100) NOT NULL,
    tienda         VARCHAR(100) NOT NULL,
    precio         DECIMAL(8,2) NOT NULL,
    fecha_consulta DATE NOT NULL,
    codigo_postal  CHAR(5) NOT NULL,
    fuente_url     VARCHAR(500) NOT NULL
);

INSERT INTO carga_precio (nombre, marca, tienda, precio, fecha_consulta, codigo_postal, fuente_url) VALUES
    ('Crema de cacao con avellanas original', 'Nocilla', 'Mercadona', 2.95, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/16264/crema-cacao-con-avellanas-nocilla-original-bote'),
    ('Crema de cacao con avellanas original', 'Nocilla', 'DIA', 3.99, '2026-11-06', '41010', 'https://www.dia.es/chocolates-y-golosinas/cremas-de-cacao-y-de-untar/p/101751'),
    ('Café molido natural', 'Saimaza', 'Mercadona', 3.95, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/11853/cafe-molido-natural-saimaza-paquete'),
    ('Café molido natural', 'Saimaza', 'DIA', 4.19, '2026-11-06', '41010', 'https://www.dia.es/cafe-cacao-e-infusiones/cafe-molido/p/288'),
    ('Chocolate puro con almendras enteras', 'Valor', 'Mercadona', 3.95, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/12130/chocolate-puro-valor-con-almendras-enteras-tableta'),
    ('Chocolate puro con almendras enteras', 'Valor', 'DIA', 4.95, '2026-11-06', '41010', 'https://www.dia.es/chocolates-y-golosinas/chocolate-negro/p/109821'),
    ('Surtido de bombones Caja Roja', 'Nestlé', 'Mercadona', 5.60, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/8920/surtido-bombones-caja-roja-nestle-caja'),
    ('Surtido de bombones Caja Roja', 'Nestlé', 'DIA', 6.95, '2026-11-06', '41010', 'https://www.dia.es/chocolates-y-golosinas/chocolatinas-y-bombones/p/24020'),
    ('Cerveza especial', 'Estrella Galicia', 'Mercadona', 8.16, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/66587/cerveza-especial-estrella-galicia-pack-12'),
    ('Cerveza especial', 'Estrella Galicia', 'DIA', 7.78, '2026-11-06', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/cervezas/p/10681'),
    ('Bebida láctea desnatada Omega 3', 'Puleva', 'Mercadona', 10.14, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/10146/bebida-lactea-omega-3-puleva-con-leche-desnatada-pack-6'),
    ('Bebida láctea desnatada Omega 3', 'Puleva', 'DIA', 11.34, '2026-11-06', '41010', 'https://www.dia.es/huevos-leche-y-mantequilla/leche-sin-lactosa-y-enriquecidas/p/30052P6'),
    ('Crema de galleta caramelizada Biscoff', 'Lotus', 'Mercadona', 2.50, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/18787/crema-galleta-caramelizada-lotus-biscoff-tarro'),
    ('Crema de galleta caramelizada Biscoff', 'Lotus', 'DIA', 2.99, '2026-11-06', '41010', 'https://www.dia.es/chocolates-y-golosinas/cremas-de-cacao-y-de-untar/p/265005'),
    ('Enjuague bucal Cuidado Total', 'Listerine', 'Mercadona', 3.95, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/23066/enjuague-bucal-cuidado-total-listerine-menta-botella'),
    ('Enjuague bucal Cuidado Total', 'Listerine', 'DIA', 5.15, '2026-11-06', '41010', 'https://www.dia.es/higiene-y-cuidado-del-cuerpo/higiene-bucal/p/52036'),
    ('Bombones de chocolate con leche Lindor', 'Lindt', 'Mercadona', 9.95, '2026-11-06', '41010', 'https://tienda.mercadona.es/product/86496/bombones-chocolate-con-leche-lindor-lindt-caja'),
    ('Bombones de chocolate con leche Lindor', 'Lindt', 'DIA', 9.99, '2026-11-06', '41010', 'https://www.dia.es/chocolates-y-golosinas/chocolatinas-y-bombones/p/45440'),
    ('Cerveza sin filtrar', 'El Águila', 'Mercadona', 0.89, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/27456/cerveza-aguila-sin-filtrar-botellin'),
    ('Cerveza sin filtrar', 'El Águila', 'DIA', 0.94, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/cervezas/p/259406'),
    ('Whisky escocés', 'J&B', 'Mercadona', 11.95, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/28613/whisky-escoces-jb-botella'),
    ('Whisky escocés', 'J&B', 'DIA', 10.99, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/ron-y-whisky/p/947'),
    ('Vino tinto reserva DO Rioja', 'Coto de Imaz', 'Mercadona', 8.80, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/66346/vino-tinto-do-rioja-coto-imaz-reserva-botella'),
    ('Vino tinto reserva DO Rioja', 'Coto de Imaz', 'DIA', 7.95, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/vino-tinto/p/134741'),
    ('Licor de anís dulce', 'La Castellana', 'Mercadona', 9.35, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/28381/licor-anis-dulce-castellana-botella'),
    ('Licor de anís dulce', 'La Castellana', 'DIA', 8.28, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/cremas-licores-y-brandy/p/205046'),
    ('Refresco de cola', 'Coca-Cola', 'Mercadona', 2.19, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/27342/refresco-coca-cola-botella'),
    ('Refresco de cola', 'Coca-Cola', 'DIA', 2.39, '2026-11-07', '41010', 'https://www.dia.es/agua-y-refrescos/cola/p/659'),
    ('Mayonesa', 'Ybarra', 'Mercadona', 2.45, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/17038/mayonesa-ybarra-bote'),
    ('Mayonesa', 'Ybarra', 'DIA', 2.49, '2026-11-07', '41010', 'https://www.dia.es/aceites-salsas-y-especias/ketchup-mayonesa-y-mostaza/p/195515'),
    ('Agua mineral natural', 'Font Vella', 'Mercadona', 0.77, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/27204/agua-mineral-grande-font-vella-mineralizacion-debil-botella'),
    ('Agua mineral natural', 'Font Vella', 'DIA', 0.73, '2026-11-07', '41010', 'https://www.dia.es/agua-y-refrescos/agua/p/85'),
    ('Refresco de té sabor limón', 'Fuze Tea', 'Mercadona', 1.49, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/11688/refresco-te-sabor-limon-fuze-tea-bajo-calorias-botella'),
    ('Refresco de té sabor limón', 'Fuze Tea', 'DIA', 2.09, '2026-11-07', '41010', 'https://www.dia.es/agua-y-refrescos/te-frio/p/305359'),
    ('Aperitivo de patata original', 'Pringles', 'Mercadona', 1.90, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/33555/aperitivo-patata-sabor-original-pringles-bote'),
    ('Aperitivo de patata original', 'Pringles', 'DIA', 2.65, '2026-11-07', '41010', 'https://www.dia.es/aperitivos-y-frutos-secos/patatas-fritas/p/18357'),
    ('Ron añejo', 'Barceló', 'Mercadona', 15.15, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/28757/ron-dominicano-anejo-ron-barcelo-botella'),
    ('Ron añejo', 'Barceló', 'DIA', 15.45, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/ron-y-whisky/p/103004'),
    ('Whisky escocés Red Label', 'Johnnie Walker', 'Mercadona', 15.50, '2026-11-07', '41010', 'https://tienda.mercadona.es/product/28610/whisky-escoces-red-label-johnnie-walker-botella'),
    ('Whisky escocés Red Label', 'Johnnie Walker', 'DIA', 12.99, '2026-11-07', '41010', 'https://www.dia.es/cervezas-vinos-y-licores/ron-y-whisky/p/7772');

-- 6. Guardar los precios, buscando el id del producto y de la tienda por su nombre.
INSERT INTO precio_producto (producto_id, tienda_id, precio, fecha_consulta, codigo_postal, fuente_url)
SELECT p.id, t.id, c.precio, c.fecha_consulta, c.codigo_postal, c.fuente_url
FROM carga_precio c
JOIN producto p ON p.nombre = c.nombre AND p.marca = c.marca
JOIN tienda t ON t.nombre = c.tienda
ON DUPLICATE KEY UPDATE
    precio = c.precio,
    fuente_url = c.fuente_url;

COMMIT;

SET SQL_SAFE_UPDATES = 1;

-- 7. Comprobación: deben salir 20 productos y 2 precios por producto.
SELECT p.id, p.nombre, p.marca, COUNT(pp.id) AS precios
FROM producto p
LEFT JOIN precio_producto pp ON pp.producto_id = p.id
GROUP BY p.id, p.nombre, p.marca
ORDER BY p.id;
