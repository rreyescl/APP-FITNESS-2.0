-- Identidad (Incremento 1). Solo datos ficticios. Ver mapa de controles D-014, sección 3.
CREATE TABLE person (
    id               uuid PRIMARY KEY,
    email_normalized text        NOT NULL,
    display_name     text        NOT NULL,
    status           text        NOT NULL CHECK (status IN ('PENDING', 'ACTIVE')),
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    verified_at      timestamptz,
    CONSTRAINT person_email_uk UNIQUE (email_normalized),
    CONSTRAINT person_email_len CHECK (char_length(email_normalized) <= 254)
);

CREATE TABLE credential (
    person_id     uuid PRIMARY KEY REFERENCES person (id) ON DELETE CASCADE,
    password_hash text        NOT NULL,
    changed_at    timestamptz NOT NULL
);

CREATE TABLE teacher_profile (
    person_id  uuid PRIMARY KEY REFERENCES person (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL
);

CREATE TABLE terms_acceptance (
    id          uuid PRIMARY KEY,
    person_id   uuid        NOT NULL REFERENCES person (id) ON DELETE CASCADE,
    version     text        NOT NULL,
    accepted_at timestamptz NOT NULL
);
CREATE INDEX terms_acceptance_person_ix ON terms_acceptance (person_id);

-- Tokens de un solo uso. Solo se guarda la huella (SHA-256), nunca el valor.
CREATE TABLE one_time_token (
    id         uuid PRIMARY KEY,
    person_id  uuid        NOT NULL REFERENCES person (id) ON DELETE CASCADE,
    purpose    text        NOT NULL CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RECOVERY')),
    token_hash bytea       NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL,
    CONSTRAINT one_time_token_hash_uk UNIQUE (token_hash),
    CONSTRAINT one_time_token_hash_len CHECK (octet_length(token_hash) = 32)
);
CREATE INDEX one_time_token_person_ix ON one_time_token (person_id, purpose);

-- Auditoría de negocio: solo añadir. Sin correo, contraseñas, tokens ni direcciones de red.
CREATE TABLE audit_event (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at   timestamptz NOT NULL,
    person_id     uuid,
    context       text        NOT NULL,
    action        text        NOT NULL,
    resource_type text        NOT NULL,
    resource_id   text,
    outcome       text        NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE'))
);
CREATE INDEX audit_event_person_ix ON audit_event (person_id, occurred_at);

-- Registro técnico del retardo progresivo. Clave con huella; contiene el origen solo como huella.
CREATE TABLE login_throttle (
    scope           text        NOT NULL CHECK (scope IN ('ACCOUNT', 'ORIGIN')),
    key_hash        text        NOT NULL,
    failures        integer     NOT NULL,
    last_failure_at timestamptz NOT NULL,
    blocked_until   timestamptz,
    PRIMARY KEY (scope, key_hash)
);

GRANT SELECT, INSERT, UPDATE, DELETE ON person, credential, teacher_profile, one_time_token, login_throttle TO ${app_role};
GRANT SELECT, INSERT ON terms_acceptance TO ${app_role};
GRANT SELECT, INSERT ON audit_event TO ${app_role};
