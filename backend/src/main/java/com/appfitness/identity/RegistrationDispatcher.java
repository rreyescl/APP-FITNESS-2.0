package com.appfitness.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Completa el registro después de responder, para que el tiempo de respuesta no revele si la cuenta existe. */
@Component
class RegistrationDispatcher {
    private static final Logger log = LoggerFactory.getLogger(RegistrationDispatcher.class);
    private final RegistrationService registration;

    RegistrationDispatcher(RegistrationService registration) {
        this.registration = registration;
    }

    @Async
    public void complete(RegistrationService.Prepared prepared) {
        try {
            registration.complete(prepared);
        } catch (DataIntegrityViolationException race) {
            // Registro simultáneo del mismo correo: la unicidad de la base ya decidió; no hay nada más que hacer.
        } catch (RuntimeException e) {
            log.warn("No se pudo completar un registro", e);
        }
    }
}
