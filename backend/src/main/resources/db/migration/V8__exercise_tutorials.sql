-- Catálogo real: tutorial opcional de YouTube y origen de cada ejercicio. El contenido del catálogo NO está en esta
-- migración: lo carga el importador desde el archivo de referencia (fuera del repositorio), de forma idempotente.
ALTER TABLE exercise ADD COLUMN tutorial_url text;
ALTER TABLE exercise ADD COLUMN source text NOT NULL DEFAULT 'GENERIC';
ALTER TABLE exercise ADD CONSTRAINT exercise_source_check CHECK (source IN ('GENERIC', 'CATALOG_IMPORT'));
-- Solo HTTPS y solo dominios de YouTube, con la forma de un video (watch?v=, shorts/ o youtu.be/).
ALTER TABLE exercise ADD CONSTRAINT exercise_tutorial_url_check CHECK (tutorial_url IS NULL OR (
    char_length(tutorial_url) <= 200 AND (
        tutorial_url ~ '^https://(www\.)?youtube\.com/shorts/[A-Za-z0-9_-]{6,20}([?][A-Za-z0-9_=&.-]*)?$'
     OR tutorial_url ~ '^https://(www\.)?youtube\.com/watch[?]([A-Za-z0-9_=.-]+&)*v=[A-Za-z0-9_-]{6,20}(&[A-Za-z0-9_=&.-]*)?$'
     OR tutorial_url ~ '^https://youtu\.be/[A-Za-z0-9_-]{6,20}([?][A-Za-z0-9_=&.-]*)?$')));
-- El archivo de referencia no indica si un ejercicio es por repeticiones o por tiempo: no se inventa.
ALTER TABLE exercise DROP CONSTRAINT exercise_kind_check;
ALTER TABLE exercise ADD CONSTRAINT exercise_kind_check CHECK (kind IN ('REPETITIONS', 'TIME', 'UNSPECIFIED'));

-- Trazabilidad de cada importación (huella del archivo y resultado).
CREATE TABLE catalog_import (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    file_sha256  text        NOT NULL,
    imported_at  timestamptz NOT NULL,
    rows_read    integer     NOT NULL,
    unique_names integer     NOT NULL,
    inserted     integer     NOT NULL,
    updated      integer     NOT NULL,
    deactivated  integer     NOT NULL
);
GRANT SELECT ON catalog_import TO ${app_role};
