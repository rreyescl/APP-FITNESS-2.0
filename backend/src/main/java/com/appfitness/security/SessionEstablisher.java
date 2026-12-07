package com.appfitness.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * Inicia la sesión de una persona. Descarta cualquier sesión previa y crea otra con un identificador nuevo
 * (protección contra fijación). No concede permisos: los perfiles se validan en cada solicitud.
 */
@Component
public class SessionEstablisher {
    private final SecurityContextRepository contexts;

    SessionEstablisher(SecurityContextRepository contexts) {
        this.contexts = contexts;
    }

    public void establish(HttpServletRequest req, HttpServletResponse res, UUID personId, long credentialStamp) {
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        req.getSession(true);
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(new PersonPrincipal(personId, credentialStamp), null,
                AuthorityUtils.createAuthorityList(List.<String>of().toArray(String[]::new)));
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        contexts.saveContext(ctx, req, res);
    }
}
