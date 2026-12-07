package com.appfitness.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tokens de un solo uso: 256 bits aleatorios, solo se guarda la huella SHA-256, vencen y se consumen de forma atómica.
 */
@Service
public class TokenService {
    public enum Purpose { EMAIL_VERIFICATION, PASSWORD_RECOVERY }

    private static final int MAX_TOKEN_CHARS = 64;
    private final SecureRandom random = new SecureRandom();
    private final JdbcClient jdbc;
    private final Clock clock;

    public TokenService(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /**
     * Serializa las emisiones de tokens de una persona dentro de la transacción actual (bloqueo asesor de PostgreSQL).
     * Evita que dos solicitudes simultáneas dejen dos tokens válidos. Solo toma bloqueos de tokens después de este,
     * y la verificación no bloquea a la persona, por lo que no hay bloqueos cruzados.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void lockPerson(UUID personId) {
        jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:k, 0))) l")
                .param("k", "token:" + personId).query(Integer.class).single();
    }

    /** Decide si se puede emitir otro enlace: respeta el intervalo mínimo y el límite diario. Requiere {@link #lockPerson}. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean mayReissue(UUID personId, Purpose purpose, Duration cooldown, int dailyLimit) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int count = jdbc.sql("SELECT count(*) FROM one_time_token WHERE person_id = :p AND purpose = :purpose AND created_at > :day")
                .param("p", personId).param("purpose", purpose.name()).param("day", now.minusHours(24))
                .query(Integer.class).single();
        OffsetDateTime last = jdbc.sql("SELECT max(created_at) FROM one_time_token WHERE person_id = :p AND purpose = :purpose")
                .param("p", personId).param("purpose", purpose.name()).query(OffsetDateTime.class).optional().orElse(null);
        boolean cooled = last == null || !last.plus(cooldown).isAfter(now);
        return cooled && count < dailyLimit;
    }

    /** Datos de un token válido. */
    public record TokenInfo(UUID personId, boolean requiresNewPassword) {}

    @Transactional
    public String issue(UUID personId, Purpose purpose, Duration ttl) {
        return issue(personId, purpose, ttl, false);
    }

    /**
     * Emite un token nuevo e invalida los anteriores sin usar del mismo propósito y persona.
     * @param requiresNewPassword el titular debe fijar una contraseña nueva al usarlo (cuenta reanudada, D-034).
     */
    @Transactional
    public String issue(UUID personId, Purpose purpose, Duration ttl, boolean requiresNewPassword) {
        lockPerson(personId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        jdbc.sql("UPDATE one_time_token SET used_at = :now WHERE person_id = :p AND purpose = :purpose AND used_at IS NULL")
                .param("now", now).param("p", personId).param("purpose", purpose.name()).update();
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        jdbc.sql("""
                INSERT INTO one_time_token (id, person_id, purpose, token_hash, expires_at, created_at, requires_new_password)
                VALUES (:id, :p, :purpose, :h, :exp, :now, :rnp)
                """)
                .param("id", UUID.randomUUID()).param("p", personId).param("purpose", purpose.name())
                .param("h", hash(token)).param("exp", now.plus(ttl)).param("now", now).param("rnp", requiresNewPassword).update();
        return token;
    }

    /** Consulta un token sin consumirlo. */
    @Transactional(readOnly = true)
    public Optional<TokenInfo> peek(String token, Purpose purpose) {
        if (token == null || token.isEmpty() || token.length() > MAX_TOKEN_CHARS) return Optional.empty();
        return jdbc.sql("""
                SELECT person_id, requires_new_password FROM one_time_token
                WHERE token_hash = :h AND purpose = :purpose AND used_at IS NULL AND expires_at > :now
                """)
                .param("h", hash(token)).param("purpose", purpose.name()).param("now", OffsetDateTime.now(clock))
                .query((rs, i) -> new TokenInfo(rs.getObject("person_id", UUID.class), rs.getBoolean("requires_new_password")))
                .optional();
    }

    /**
     * Anota un intento fallido con un token todavía válido. Debe llamarse fuera de la transacción que lo rechaza, para
     * que persista. Al llegar al máximo, el token queda invalidado. Atómico ante intentos simultáneos.
     */
    @Transactional
    public void recordFailedAttempt(String token, Purpose purpose, int maxAttempts) {
        if (token == null || token.isEmpty() || token.length() > MAX_TOKEN_CHARS) return;
        OffsetDateTime now = OffsetDateTime.now(clock);
        jdbc.sql("""
                UPDATE one_time_token
                SET failed_attempts = failed_attempts + 1,
                    used_at = CASE WHEN failed_attempts + 1 >= :max THEN :now ELSE used_at END
                WHERE token_hash = :h AND purpose = :purpose AND used_at IS NULL AND expires_at > :now
                """)
                .param("max", maxAttempts).param("now", now).param("h", hash(token)).param("purpose", purpose.name()).update();
    }

    /** Invalida los tokens sin usar de una persona y propósito. */
    @Transactional
    public void revokeAll(UUID personId, Purpose purpose) {
        jdbc.sql("UPDATE one_time_token SET used_at = :now WHERE person_id = :p AND purpose = :purpose AND used_at IS NULL")
                .param("now", OffsetDateTime.now(clock)).param("p", personId).param("purpose", purpose.name()).update();
    }

    /** Consume el token si es válido, no vencido y no usado. Atómico: un solo uso. */
    @Transactional
    public Optional<TokenInfo> consume(String token, Purpose purpose) {
        if (token == null || token.isEmpty() || token.length() > MAX_TOKEN_CHARS) return Optional.empty();
        OffsetDateTime now = OffsetDateTime.now(clock);
        return jdbc.sql("""
                UPDATE one_time_token SET used_at = :now
                WHERE token_hash = :h AND purpose = :purpose AND used_at IS NULL AND expires_at > :now
                RETURNING person_id, requires_new_password
                """)
                .param("now", now).param("h", hash(token)).param("purpose", purpose.name())
                .query((rs, i) -> new TokenInfo(rs.getObject("person_id", UUID.class), rs.getBoolean("requires_new_password")))
                .optional();
    }

    /** Huella SHA-256 de un valor de enlace. Se usa para guardar tokens sin su valor en claro. */
    public static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
