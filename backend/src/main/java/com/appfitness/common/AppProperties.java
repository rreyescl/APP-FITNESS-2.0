package com.appfitness.common;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuración propia (prefijo "af"). Los valores de tiempo y límites son provisionales y revisables (D-032 PR-22). */
@ConfigurationProperties(prefix = "af")
public record AppProperties(
        String publicBaseUrl,
        String mailFrom,
        String termsVersion,
        Session session,
        Tokens tokens,
        Auth auth,
        Invitations invitations,
        Planning planning,
        Places places) {

    /** Valores provisionales y configurables (D-032 PR-20.13 y PR-22): no hay cifras aprobadas. */
    public record Invitations(Duration ttl, Duration resendCooldown, int dailyLimit, int maxPending) {}

    /** Zona con la que se calcula «hoy» frente a las fechas de calendario de las planificaciones (vacía: la del servidor). */
    public record Planning(String calendarZone) {}
    /** Límites provisionales y configurables de lugares e inventario (P-09). */
    public record Places(int maxPerStudent, int maxCustomItems, int nameMaxLength, int labelMaxLength) {}

    public record Session(Duration absoluteMax, boolean cookieSecure) {}

    public record Tokens(Duration emailVerificationTtl, Duration passwordRecoveryTtl, Duration resendCooldown, int resendDailyLimit,
                         int verificationMaxAttempts) {}

    public record Auth(int passwordMinLength, int passwordMaxLength, Throttle throttle) {}

    public record Throttle(int threshold, long baseSeconds, long maxSeconds, int originThreshold) {}
}
