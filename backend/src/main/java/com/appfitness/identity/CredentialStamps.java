package com.appfitness.identity;

import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Generación vigente de la credencial de una persona (aumenta con cada cambio de contraseña). */
@Component
public class CredentialStamps {
    private final JdbcClient jdbc;

    CredentialStamps(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public OptionalLong current(UUID personId) {
        return jdbc.sql("SELECT generation FROM credential WHERE person_id = :p").param("p", personId)
                .query(Long.class).optional().map(OptionalLong::of).orElse(OptionalLong.empty());
    }
}
