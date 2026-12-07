package com.appfitness;

import com.appfitness.mail.MailGateway;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/** Piezas compartidas por las pruebas de integración. */
final class TestSupport {
    private TestSupport() {}

    static String env(String name) {
        String v = System.getenv(name);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Falta la variable " + name + ". Cargue .env.local (ver README).");
        }
        return v;
    }

    static JdbcTemplate migratorJdbc() {
        DataSource ds = DataSourceBuilder.create().url(env("AF_TEST_DB_URL"))
                .username(env("AF_DB_MIGRATOR_USER")).password(env("AF_DB_MIGRATOR_PASSWORD")).build();
        return new JdbcTemplate(ds);
    }

    /** Reloj mutable para probar vencimientos sin esperar. */
    static final class MutableClock extends Clock {
        private volatile Instant now = Instant.parse("2026-12-06T12:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        void reset() { now = Instant.parse("2026-12-06T12:00:00Z"); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    static final class CapturingMail implements MailGateway {
        final List<OutgoingMail> sent = new CopyOnWriteArrayList<>();
        @Override public void send(OutgoingMail mail) { sent.add(mail); }
        void clear() { sent.clear(); }
        static String tokenOf(OutgoingMail m) {
            Matcher x = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(m.text());
            if (!x.find()) throw new IllegalStateException("sin token");
            return x.group(1);
        }
    }

    /** Ejecutor de @Async que cuenta las tareas en curso, para esperar a que termine el correo sin dormir. */
    static final class TrackingExecutor extends org.springframework.core.task.SimpleAsyncTaskExecutor {
        private final java.util.concurrent.atomic.AtomicInteger inflight = new java.util.concurrent.atomic.AtomicInteger();

        TrackingExecutor() {
            super("test-async-");
            setTaskDecorator(task -> {
                inflight.incrementAndGet();
                return () -> {
                    try { task.run(); } finally { inflight.decrementAndGet(); }
                };
            });
        }

        boolean idle() { return inflight.get() == 0; }
    }

    @TestConfiguration
    static class Config {
        @Bean("taskExecutor") TrackingExecutor trackingExecutor() { return new TrackingExecutor(); }
        @Bean @Primary MutableClock testClock() { return new MutableClock(); }
        @Bean @Primary CapturingMail testMailGateway() { return new CapturingMail(); }
    }
}
