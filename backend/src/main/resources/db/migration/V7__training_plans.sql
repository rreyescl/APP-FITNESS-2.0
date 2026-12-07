-- Planificaciones de entrenamiento (demo vertical). D-004, D-007, D-017, D-023, D-027 y D-029.
-- Catálogo central de ejercicios (D-015): contenido de plataforma, no datos personales ni de demostración.
CREATE TABLE exercise (
    id     uuid PRIMARY KEY,
    name   text    NOT NULL,
    kind   text    NOT NULL CHECK (kind IN ('REPETITIONS', 'TIME')),
    active boolean NOT NULL DEFAULT true,
    CONSTRAINT exercise_name_uk UNIQUE (name)
);

-- Catálogo central de parámetros de prescripción (D-007, complemento EJE-09): vocabulario común con magnitud,
-- unidad, tipo y rango.
CREATE TABLE prescription_parameter (
    code       text PRIMARY KEY,
    label      text    NOT NULL,
    unit       text    NOT NULL,
    value_type text    NOT NULL CHECK (value_type IN ('INTEGER', 'DECIMAL')),
    min_value  numeric NOT NULL,
    max_value  numeric NOT NULL,
    sort_order integer NOT NULL
);

-- Planificación: pertenece al profesor y está destinada a un alumno a través de una vinculación.
CREATE TABLE training_plan (
    id                   uuid PRIMARY KEY,
    teacher_id           uuid        NOT NULL REFERENCES person (id),
    student_id           uuid        NOT NULL REFERENCES person (id),
    link_id              uuid        NOT NULL REFERENCES teacher_student_link (id),
    latest_version       integer     NOT NULL,
    published_version    integer,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    CONSTRAINT plan_not_self CHECK (teacher_id <> student_id),
    CONSTRAINT plan_published_le_latest CHECK (published_version IS NULL OR published_version <= latest_version)
);
CREATE INDEX training_plan_link_ix ON training_plan (link_id);
CREATE INDEX training_plan_teacher_ix ON training_plan (teacher_id, updated_at);
CREATE INDEX training_plan_student_ix ON training_plan (student_id);

-- Versión integral e inmutable (D-023): cada guardado crea una versión nueva con la fotografía completa.
-- Solo se puede marcar su publicación; el contenido no se modifica nunca.
CREATE TABLE training_plan_version (
    plan_id         uuid        NOT NULL REFERENCES training_plan (id),
    version         integer     NOT NULL,
    snapshot_format integer     NOT NULL,
    snapshot        jsonb       NOT NULL,
    name            text        NOT NULL,
    start_date      date        NOT NULL,
    end_date        date        NOT NULL,
    created_at      timestamptz NOT NULL,
    created_by      uuid        NOT NULL REFERENCES person (id),
    published_at    timestamptz,
    published_by    uuid REFERENCES person (id),
    PRIMARY KEY (plan_id, version),
    CONSTRAINT plan_version_dates CHECK (end_date >= start_date),
    CONSTRAINT plan_version_positive CHECK (version >= 1)
);

ALTER TABLE training_plan ADD CONSTRAINT plan_latest_fk FOREIGN KEY (id, latest_version)
    REFERENCES training_plan_version (plan_id, version) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE training_plan ADD CONSTRAINT plan_published_fk FOREIGN KEY (id, published_version)
    REFERENCES training_plan_version (plan_id, version) DEFERRABLE INITIALLY DEFERRED;

GRANT SELECT ON exercise, prescription_parameter TO ${app_role};
GRANT SELECT, INSERT, UPDATE ON training_plan TO ${app_role};
-- Inmutabilidad en el motor: la aplicación inserta versiones y solo puede registrar su publicación.
GRANT SELECT, INSERT ON training_plan_version TO ${app_role};
GRANT UPDATE (published_at, published_by) ON training_plan_version TO ${app_role};

INSERT INTO prescription_parameter (code, label, unit, value_type, min_value, max_value, sort_order) VALUES
    ('sets', 'Series', 'series', 'INTEGER', 1, 20, 1),
    ('reps', 'Repeticiones', 'repeticiones', 'INTEGER', 1, 200, 2),
    ('duration_s', 'Duración', 'segundos', 'INTEGER', 5, 10800, 3),
    ('load_kg', 'Carga', 'kg', 'DECIMAL', 0, 500, 4);

-- Catálogo inicial mínimo y genérico (nombres comunes de ejercicios; no proviene del sistema de muestra).
INSERT INTO exercise (id, name, kind) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Sentadilla con barra', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000002', 'Sentadilla goblet', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000003', 'Peso muerto rumano', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000004', 'Zancadas', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000005', 'Hip thrust', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000006', 'Prensa de piernas', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000007', 'Extensión de cuádriceps', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000008', 'Curl femoral', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000009', 'Elevación de talones', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000010', 'Press de banca', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000011', 'Press inclinado con mancuernas', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000012', 'Flexiones de brazos', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000013', 'Press militar', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000014', 'Elevaciones laterales', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000015', 'Dominadas', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000016', 'Jalón al pecho', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000017', 'Remo con barra', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000018', 'Remo con mancuerna', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000019', 'Curl de bíceps', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000020', 'Extensión de tríceps en polea', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000021', 'Fondos en banco', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000022', 'Plancha abdominal', 'TIME'),
    ('00000000-0000-4000-8000-000000000023', 'Plancha lateral', 'TIME'),
    ('00000000-0000-4000-8000-000000000024', 'Crunch abdominal', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000025', 'Elevación de piernas', 'REPETITIONS'),
    ('00000000-0000-4000-8000-000000000026', 'Bicicleta estática', 'TIME'),
    ('00000000-0000-4000-8000-000000000027', 'Cinta de correr', 'TIME'),
    ('00000000-0000-4000-8000-000000000028', 'Remo ergómetro', 'TIME'),
    ('00000000-0000-4000-8000-000000000029', 'Saltos de cuerda', 'TIME'),
    ('00000000-0000-4000-8000-000000000030', 'Burpees', 'REPETITIONS');
