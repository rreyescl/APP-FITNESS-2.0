package com.appfitness.audit;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Auditoría de negocio, solo añadir, en la misma transacción que la operación (AUD-05).
 * No recibe correos, contraseñas, tokens ni direcciones de red.
 */
@Service
public class AuditService {
    public enum Outcome { SUCCESS, FAILURE }

    private final JdbcClient jdbc;
    private final Clock clock;

    public AuditService(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID personId, String context, String action, String resourceType, String resourceId, Outcome outcome) {
        jdbc.sql("""
                INSERT INTO audit_event (occurred_at, person_id, context, action, resource_type, resource_id, outcome)
                VALUES (:at, :person, :ctx, :action, :rtype, :rid, :outcome)
                """)
                .param("at", OffsetDateTime.now(clock))
                .param("person", personId)
                .param("ctx", context)
                .param("action", action)
                .param("rtype", resourceType)
                .param("rid", resourceId)
                .param("outcome", outcome.name())
                .update();
    }
}
