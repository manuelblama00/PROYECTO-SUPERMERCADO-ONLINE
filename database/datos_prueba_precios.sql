USE supermercado_inteligente;

INSERT IGNORE INTO tienda (nombre) VALUES ('Mercadona'), ('DIA');

-- Mercadona: 2,95 € por bote
INSERT INTO precio_producto
(producto_id, tienda_id, precio, fecha_consulta, codigo_postal, fuente_url)
SELECT p.id, t.id, 2.95, '2026-11-06', '41010',
       'https://tienda.mercadona.es/product/16264/crema-cacao-con-avellanas-nocilla-original-bote'
FROM producto p
         JOIN tienda t ON t.nombre = 'Mercadona'
WHERE p.nombre = 'Crema de cacao con avellanas original'
  AND p.marca = 'Nocilla' AND p.contenido = 360
  AND p.unidad_medida = 'g' AND p.unidades_pack = 1
    ON DUPLICATE KEY UPDATE precio = VALUES(precio), fuente_url = VALUES(fuente_url);

-- DIA: 3,99 € por bote
INSERT INTO precio_producto
(producto_id, tienda_id, precio, fecha_consulta, codigo_postal, fuente_url)
SELECT p.id, t.id, 3.99, '2026-11-06', '41010',
       'https://www.dia.es/chocolates-y-golosinas/cremas-de-cacao-y-de-untar/p/101751'
FROM producto p
         JOIN tienda t ON t.nombre = 'DIA'
WHERE p.nombre = 'Crema de cacao con avellanas original'
  AND p.marca = 'Nocilla' AND p.contenido = 360
  AND p.unidad_medida = 'g' AND p.unidades_pack = 1
    ON DUPLICATE KEY UPDATE precio = VALUES(precio), fuente_url = VALUES(fuente_url);