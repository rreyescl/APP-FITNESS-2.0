package com.appfitness.security;

import java.util.UUID;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.stereotype.Component;

/** Cierra todas las sesiones de una persona (recuperación de contraseña, CA-05). */
@Component
public class SessionRevoker {
    private final FindByIndexNameSessionRepository<?> sessions;

    SessionRevoker(FindByIndexNameSessionRepository<?> sessions) {
        this.sessions = sessions;
    }

    public void revokeAll(UUID personId) {
        sessions.findByPrincipalName(personId.toString()).keySet().forEach(sessions::deleteById);
    }
}
