package com.appfitness.common;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.MDC;

/**
 * Escribe un error desde un filtro con exactamente la misma forma que {@link GlobalExceptionHandler} (RFC 9457), para
 * que un rechazo por contexto o por seguridad no se distinga de un recurso inexistente por el cuerpo de la respuesta.
 */
public final class ProblemWriter {
    private ProblemWriter() {}

    public static void write(HttpServletResponse res, int status, String code) throws IOException {
        res.setStatus(status);
        res.setContentType("application/problem+json");
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String cid = MDC.get(CorrelationFilter.MDC_KEY);
        res.getWriter().write("{\"status\":" + status + ",\"title\":\"" + code + "\",\"code\":\"" + code
                + "\",\"correlationId\":" + (cid == null ? "null" : "\"" + cid + "\"") + "}");
    }
}
