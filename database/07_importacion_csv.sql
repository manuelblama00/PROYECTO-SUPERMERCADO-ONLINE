-- Recibos de lotes CSV. El archivo original no se almacena.
USE supermercado_inteligente;
CREATE TABLE IF NOT EXISTS importacion_csv (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sha256 CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    version_formato INT NOT NULL DEFAULT 1,
    usuario VARCHAR(100) NOT NULL,
    instante TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    filas INT NOT NULL,
    productos_creados INT NOT NULL,
    precios_creados INT NOT NULL,
    filas_sin_cambios INT NOT NULL,
    CONSTRAINT uq_importacion_sha UNIQUE (sha256),
    CONSTRAINT chk_importacion_contadores CHECK (
        filas BETWEEN 1 AND 1000 AND productos_creados BETWEEN 0 AND filas
        AND precios_creados BETWEEN 0 AND filas AND filas_sin_cambios BETWEEN 0 AND filas
        AND precios_creados + filas_sin_cambios = filas
    )
);
