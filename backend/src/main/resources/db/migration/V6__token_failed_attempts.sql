-- R-03 (decisión aprobada 2026-12-06): el enlace original de verificación exige la contraseña del registro.
-- Registro técnico de intentos fallidos con ese enlace: al llegar al máximo, el enlace se invalida.
ALTER TABLE one_time_token ADD COLUMN failed_attempts integer NOT NULL DEFAULT 0;
