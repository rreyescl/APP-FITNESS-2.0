-- Generación de la credencial: aumenta en cada cambio de contraseña (no en un recifrado). La sesión guarda la
-- generación con la que se inició y deja de valer si cambia (carrera entre inicio de sesión y recuperación, CA-05).
ALTER TABLE credential ADD COLUMN generation bigint NOT NULL DEFAULT 0;
