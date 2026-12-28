-- Version de token por usuario para invalidar sesiones activas.
-- Se incrementa al cerrar sesion, cambiar la contrasena o desactivar la cuenta.
ALTER TABLE usuarios
    ADD COLUMN token_version INT NOT NULL DEFAULT 0 AFTER estado;
