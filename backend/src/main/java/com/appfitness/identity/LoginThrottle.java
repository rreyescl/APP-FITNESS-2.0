package com.appfitness.identity;

import com.appfitness.common.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retardo progresivo desde el quinto fallo, sin bloqueo permanente (CA-04). Registro técnico separado de la auditoría.
 * Se aplica igual a cuentas inexistentes porque la clave es el correo normalizado, exista o no.
 * Intervalos provisionales: base * 2^(fallos - umbral), con tope.
 */
@Service
public class LoginThrottle {
    private static final Duration WINDOW = Duration.ofHours(24);
    private final JdbcClient jdbc;
    private final Clock clock;
    private final AppProperties.Throttle cfg;

    public LoginThrottle(JdbcClient jdbc, Clock clock, AppProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.cfg = props.auth().throttle();
    }

    public static String accountKey(String normalizedEmail) { return sha256("acct:" + normalizedEmail); }
    public static String originKey(String origin) { return sha256("origin:" + origin); }

    /** @return segundos de espera restantes si hay un retardo vigente. */
    @Transactional(readOnly = true)
    public Optional<Long> retryAfter(String accountKey, String originKey) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        return jdbc.sql("""
                SELECT max(blocked_until) FROM login_throttle
                WHERE ((scope = 'ACCOUNT' AND key_hash = :a) OR (scope = 'ORIGIN' AND key_hash = :o))
                  AND blocked_until > :now
                """)
                .param("a", accountKey).param("o", originKey).param("now", now)
                .query(OffsetDateTime.class).optional()
                .map(until -> Math.max(1L, Duration.between(now, until).toSeconds() + 1));
    }

    @Transactional
    public void recordFailure(String accountKey, String originKey) {
        bump("ACCOUNT", accountKey, cfg.threshold());
        bump("ORIGIN", originKey, cfg.originThreshold());
    }

    @Transactional
    public void reset(String accountKey) {
        jdbc.sql("DELETE FROM login_throttle WHERE scope = 'ACCOUNT' AND key_hash = :a").param("a", accountKey).update();
    }

    private void bump(String scope, String key, int threshold) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int failures = jdbc.sql("""
                INSERT INTO login_throttle (scope, key_hash, failures, last_failure_at)
                VALUES (:s, :k, 1, :now)
                ON CONFLICT (scope, key_hash) DO UPDATE SET
                    failures = CASE WHEN login_throttle.last_failure_at < :window THEN 1 ELSE login_throttle.failures + 1 END,
                    last_failure_at = :now
                RETURNING failures
                """)
                .param("s", scope).param("k", key).param("now", now).param("window", now.minus(WINDOW))
                .query(Integer.class).single();
        if (failures >= threshold) {
            long exp = Math.min(failures - threshold, 30);
            long seconds = Math.min(cfg.maxSeconds(), cfg.baseSeconds() * (1L << exp));
            jdbc.sql("UPDATE login_throttle SET blocked_until = :until WHERE scope = :s AND key_hash = :k")
                    .param("until", now.plusSeconds(seconds)).param("s", scope).param("k", key).update();
        }
    }

    private static String sha256(String v) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
