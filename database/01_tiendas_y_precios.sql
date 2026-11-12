-- Supermercados y precios observados. Ejecutar después de schema.sql.
-- Definición tomada de las tablas que ya usa el backend (ProductoDao.listarPrecios).
USE supermercado_inteligente;

CREATE TABLE IF NOT EXISTS tienda (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY nombre (nombre)
);

-- Una fila por observación: el precio de un producto en una tienda,
-- en una fecha y en un código postal concretos.
CREATE TABLE IF NOT EXISTS precio_producto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    producto_id BIGINT NOT NULL,
    tienda_id BIGINT NOT NULL,
    precio DECIMAL(8,2) NOT NULL,
    fecha_consulta DATE NOT NULL,
    codigo_postal CHAR(5) NOT NULL,
    fuente_url VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_observacion (producto_id, tienda_id, fecha_consulta, codigo_postal),
    KEY fk_precio_tienda (tienda_id),
    CONSTRAINT fk_precio_producto FOREIGN KEY (producto_id) REFERENCES producto (id),
    CONSTRAINT fk_precio_tienda FOREIGN KEY (tienda_id) REFERENCES tienda (id),
    CONSTRAINT chk_precio_positivo CHECK (precio > 0)
);
