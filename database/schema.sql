-- Ejecutar en MySQL Workbench o en el cliente de MySQL.
CREATE DATABASE IF NOT EXISTS supermercado_inteligente
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE supermercado_inteligente;

-- Identidad y presentación del producto. El precio irá en otra tabla,
-- porque depende del supermercado y de la fecha de consulta.
CREATE TABLE IF NOT EXISTS producto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    marca VARCHAR(100) NOT NULL,
    contenido DECIMAL(10,3) NOT NULL,
    unidad_medida VARCHAR(10) NOT NULL,
    unidades_pack INT NOT NULL DEFAULT 1,
    ean VARCHAR(13) NULL,
    CONSTRAINT uq_producto_ean UNIQUE (ean),
    CONSTRAINT chk_producto_contenido CHECK (contenido > 0),
    CONSTRAINT chk_producto_pack CHECK (unidades_pack > 0),
    CONSTRAINT chk_producto_unidad CHECK (unidad_medida IN ('g', 'ml', 'ud'))
);

CREATE TABLE IF NOT EXISTS tienda (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS precio_producto (
   id BIGINT AUTO_INCREMENT PRIMARY KEY,
   producto_id BIGINT NOT NULL,
   tienda_id BIGINT NOT NULL,
   precio DECIMAL(8,2) NOT NULL,
    fecha_consulta DATE NOT NULL,
    codigo_postal CHAR(5) NOT NULL,
    fuente_url VARCHAR(500) NOT NULL,
    CONSTRAINT fk_precio_producto FOREIGN KEY (producto_id) REFERENCES producto(id),
    CONSTRAINT fk_precio_tienda FOREIGN KEY (tienda_id) REFERENCES tienda(id),
    CONSTRAINT chk_precio_positivo CHECK (precio > 0),
    CONSTRAINT uq_observacion UNIQUE (producto_id, tienda_id, fecha_consulta, codigo_postal)
);
