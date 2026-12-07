-- Bloque 2: perfil de alumno, invitaciones y vinculaciones profesor-alumno. Solo datos ficticios.
CREATE TABLE student_profile (
    person_id  uuid PRIMARY KEY REFERENCES person (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL
);

CREATE TABLE teacher_student_link (
    id            uuid PRIMARY KEY,
    teacher_id    uuid        NOT NULL REFERENCES person (id),
    student_id    uuid        NOT NULL REFERENCES person (id),
    status        text        NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    started_at    timestamptz NOT NULL,
    ended_at      timestamptz,
    ended_by      uuid REFERENCES person (id),
    invitation_id uuid,
    CONSTRAINT link_not_self CHECK (teacher_id <> student_id),
    CONSTRAINT link_end_coherent CHECK ((status = 'ACTIVE' AND ended_at IS NULL AND ended_by IS NULL)
                                     OR (status = 'ENDED' AND ended_at IS NOT NULL AND ended_by IS NOT NULL))
);
-- Una sola vinculación vigente por par. Las finalizadas se conservan como historial.
CREATE UNIQUE INDEX link_active_uk ON teacher_student_link (teacher_id, student_id) WHERE status = 'ACTIVE';
CREATE INDEX link_student_ix ON teacher_student_link (student_id, status);
CREATE INDEX link_teacher_ix ON teacher_student_link (teacher_id, status);

-- Estados internos. DECLINED (rechazada por el invitado) se muestra al profesor como Pendiente. Vencida se calcula.
CREATE TABLE invitation (
    id            uuid PRIMARY KEY,
    teacher_id    uuid        NOT NULL REFERENCES person (id),
    invited_email text        NOT NULL,
    status        text        NOT NULL CHECK (status IN ('PENDING', 'DECLINED', 'ACCEPTED', 'CANCELLED')),
    token_hash    bytea       NOT NULL,
    expires_at    timestamptz NOT NULL,
    created_at    timestamptz NOT NULL,
    updated_at    timestamptz NOT NULL,
    last_sent_at  timestamptz NOT NULL,
    accepted_by   uuid REFERENCES person (id),
    accepted_at   timestamptz,
    link_id       uuid REFERENCES teacher_student_link (id),
    CONSTRAINT invitation_token_hash_uk UNIQUE (token_hash),
    CONSTRAINT invitation_token_hash_len CHECK (octet_length(token_hash) = 32),
    CONSTRAINT invitation_email_len CHECK (char_length(invited_email) <= 254)
);
-- Una sola invitación abierta por profesor y correo.
CREATE UNIQUE INDEX invitation_open_uk ON invitation (teacher_id, invited_email) WHERE status IN ('PENDING', 'DECLINED');
CREATE INDEX invitation_teacher_ix ON invitation (teacher_id, created_at);

-- Registro técnico de envíos, para el límite diario por profesor. No depende de si el invitado tiene cuenta.
CREATE TABLE invitation_send (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    teacher_id    uuid        NOT NULL REFERENCES person (id),
    invitation_id uuid        NOT NULL REFERENCES invitation (id),
    sent_at       timestamptz NOT NULL
);
CREATE INDEX invitation_send_ix ON invitation_send (teacher_id, sent_at);

GRANT SELECT, INSERT ON student_profile, invitation_send TO ${app_role};
GRANT SELECT, INSERT, UPDATE ON teacher_student_link, invitation TO ${app_role};
