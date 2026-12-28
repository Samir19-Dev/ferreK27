-- Cambio de contrasena obligatorio en el primer acceso.
-- Las cuentas existentes conservan el acceso; las nuevas cuentas creadas con
-- una contrasena asignada por un administrador deberan cambiarla al entrar.
ALTER TABLE usuarios
    ADD COLUMN debe_cambiar_contrasena BOOLEAN NOT NULL DEFAULT FALSE;
