-- Refresh tokens rotativos con deteccion de reuso.
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expira DATETIME NOT NULL,
    revocado BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion DATETIME NOT NULL,
    CONSTRAINT fk_refresh_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT uk_refresh_hash UNIQUE (token_hash),
    INDEX idx_refresh_usuario (usuario_id),
    INDEX idx_refresh_expira (expira)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
