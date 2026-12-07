package com.appfitness.security;

import java.io.Serializable;
import java.security.Principal;
import java.util.UUID;

/**
 * Identidad guardada en la sesión. El nombre es el identificador de persona (no el correo).
 * {@code credentialStamp} es la generación de la credencial con la que se inició la sesión: si la contraseña cambia
 * después (recuperación o verificación reanudada), la sesión deja de valer aunque se haya creado tarde (carrera).
 */
public record PersonPrincipal(UUID personId, long credentialStamp) implements Principal, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getName() {
        return personId.toString();
    }
}
