-- R-03 (D-034): un enlace reemitido tras un registro duplicado exige fijar una contraseña nueva al verificar.
ALTER TABLE one_time_token ADD COLUMN requires_new_password boolean NOT NULL DEFAULT false;
