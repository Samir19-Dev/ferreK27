-- Control de intentos fallidos y bloqueo temporal de cuentas.
ALTER TABLE usuarios
    ADD COLUMN intentos_fallidos INT NOT NULL DEFAULT 0 AFTER token_version,
    ADD COLUMN bloqueado_hasta DATETIME NULL AFTER intentos_fallidos;
