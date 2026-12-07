package com.appfitness.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Atiende la solicitud de recuperación después de responder (REC-05): la respuesta HTTP tarda lo mismo exista o no la
 * cuenta, porque la búsqueda, la emisión del enlace y la auditoría ocurren en segundo plano. Las reglas no cambian.
 */
@Component
class RecoveryDispatcher {
    private static final Logger log = LoggerFactory.getLogger(RecoveryDispatcher.class);
    private final PasswordRecoveryService recovery;

    RecoveryDispatcher(PasswordRecoveryService recovery) {
        this.recovery = recovery;
    }

    @Async
    public void request(String email) {
        try {
            recovery.request(email);
        } catch (RuntimeException e) {
            // Sin el correo en el registro.
            log.warn("No se pudo procesar una solicitud de recuperación", e);
        }
    }
}
