package com.appfitness.security;

import com.appfitness.common.CorrelationFilter;
import com.appfitness.identity.PersonDirectory;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * El contexto de la ruta NO concede permisos (ADR-T06, CA-08): se comprueba contra los perfiles reales de la base
 * en cada solicitud. Sin perfil, la respuesta es la misma que la de un recurso inexistente (404 uniforme).
 */
final class ContextAccessFilter extends OncePerRequestFilter {
    private final PersonDirectory directory;

    ContextAccessFilter(PersonDirectory directory) {
        this.directory = directory;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        boolean teacher = path.equals("/api/v1/teacher") || path.startsWith("/api/v1/teacher/");
        boolean student = path.equals("/api/v1/student") || path.startsWith("/api/v1/student/");
        if (teacher || student) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean allowed = auth != null && auth.getPrincipal() instanceof PersonPrincipal p
                    && (teacher ? directory.hasTeacherProfile(p.personId()) : directory.hasStudentProfile(p.personId()));
            if (!allowed) {
                com.appfitness.common.ProblemWriter.write(res, 404, "not_found");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
