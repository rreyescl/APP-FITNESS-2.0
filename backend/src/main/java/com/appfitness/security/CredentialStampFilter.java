package com.appfitness.security;

import com.appfitness.identity.CredentialStamps;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.OptionalLong;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Cierra la sesión si la contraseña cambió después de iniciarla (CA-05). Complementa la revocación de sesiones de la
 * recuperación: cubre la sesión que un inicio de sesión concurrente crea justo después de esa revocación.
 */
final class CredentialStampFilter extends OncePerRequestFilter {
    private final CredentialStamps stamps;

    CredentialStampFilter(CredentialStamps stamps) {
        this.stamps = stamps;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof PersonPrincipal p) {
            OptionalLong current = stamps.current(p.personId());
            if (current.isEmpty() || current.getAsLong() != p.credentialStamp()) {
                HttpSession session = req.getSession(false);
                if (session != null) session.invalidate();
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(req, res);
    }
}
