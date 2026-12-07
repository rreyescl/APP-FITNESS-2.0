package com.appfitness.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import org.springframework.web.filter.OncePerRequestFilter;

/** Duración máxima absoluta de la sesión (provisional 30 días). La inactividad la gestiona Spring Session. */
final class AbsoluteSessionFilter extends OncePerRequestFilter {
    private final Duration max;
    private final Clock clock;

    AbsoluteSessionFilter(Duration max, Clock clock) {
        this.max = max;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && clock.millis() - session.getCreationTime() > max.toMillis()) {
            session.invalidate();
        }
        chain.doFilter(req, res);
    }
}
