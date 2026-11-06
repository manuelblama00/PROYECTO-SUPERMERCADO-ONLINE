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
