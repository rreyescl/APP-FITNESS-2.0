package com.appfitness.common;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Arranque seguro (ADR-T07, ADR-T11): la aplicación no arranca con secretos ausentes o de plantilla, con la misma
 * cuenta para la aplicación y las migraciones, ni con opciones inseguras fuera del perfil local. Se ejecuta antes de
 * crear el contexto y de abrir ninguna conexión. Los mensajes nombran la propiedad, nunca su valor.
 */
public class StartupSafetyPostProcessor implements EnvironmentPostProcessor, org.springframework.core.Ordered {
    private static final List<String> PLACEHOLDER_MARKERS = List.of("cambiar", "changeme", "change-me", "replace", "reemplaz", "<", "todo", "example-password");
    private static final Set<String> WEAK = Set.of("password", "secret", "admin", "postgres", "123456", "12345678", "contrasena");
    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "::1", "[::1]");

    /** Después de cargar los archivos de configuración. */
    @Override
    public int getOrder() {
        return org.springframework.core.Ordered.LOWEST_PRECEDENCE;
    }

    /** Una variable sin definir deja el marcador ${...} sin resolver: se trata como ausente, sin lanzar un error con detalles. */
    private static String prop(ConfigurableEnvironment env, String key) {
        try {
            return env.getProperty(key);
        } catch (IllegalArgumentException unresolved) {
            return null;
        }
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        List<String> problems = new ArrayList<>();
        Set<String> profiles = Set.of(env.getActiveProfiles());
        boolean local = profiles.contains("local");
        boolean https = profiles.contains("https");

        // ENV-01 y ENV-02: secretos y cuentas obligatorios, sin valores de plantilla.
        for (String key : List.of("spring.datasource.username", "spring.datasource.password", "spring.flyway.user", "spring.flyway.password")) {
            String v = prop(env, key);
            if (v == null || v.isBlank()) {
                problems.add("falta " + key + " (variable de entorno correspondiente sin definir)");
            } else if (key.endsWith("password") && isPlaceholder(v)) {
                problems.add(key + " tiene un valor de plantilla o demasiado débil: defina un valor propio");
            }
        }
        String app = prop(env, "spring.datasource.username");
        String migrator = prop(env, "spring.flyway.user");
        if (app != null && app.equals(migrator)) {
            problems.add("la cuenta de la aplicación y la de migraciones deben ser distintas (la aplicación no debe poder cambiar el esquema)");
        }
        String dbUrl = prop(env, "spring.datasource.url");
        if (dbUrl == null || dbUrl.isBlank()) problems.add("falta spring.datasource.url");

        // ENV-12: opciones inseguras solo en el perfil local.
        boolean secureCookie = env.getProperty("af.session.cookie-secure", Boolean.class, true);
        if (!secureCookie && !local) problems.add("af.session.cookie-secure=false solo se permite con el perfil local");
        if (local) {
            String address = env.getProperty("server.address");
            if (address == null || !LOOPBACK.contains(address)) {
                problems.add("el perfil local debe escuchar solo en la interfaz local (server.address=127.0.0.1)");
            }
        }
        if (https) {
            if (!secureCookie) problems.add("el perfil https exige cookies seguras");
            String base = env.getProperty("af.public-base-url", "");
            if (!base.startsWith("https://")) problems.add("el perfil https exige af.public-base-url con https://");
        }
        if (!local && !https && env.getProperty("af.public-base-url", "").startsWith("http://")
                && !isLoopbackUrl(env.getProperty("af.public-base-url", ""))) {
            problems.add("af.public-base-url con http:// solo se permite hacia localhost");
        }
        // MAIL-03: en perfiles locales el correo solo va a un servidor local.
        if (local || https) {
            String host = env.getProperty("spring.mail.host", "localhost");
            if (!LOOPBACK.contains(host.toLowerCase(Locale.ROOT))) {
                problems.add("en perfiles locales el servidor de correo debe ser local (spring.mail.host)");
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Arranque rechazado por configuración insegura o incompleta:\n - " + String.join("\n - ", problems));
        }
    }

    static boolean isPlaceholder(String value) {
        String v = value.strip().toLowerCase(Locale.ROOT);
        if (v.length() < 8 || WEAK.contains(v)) return true;
        return PLACEHOLDER_MARKERS.stream().anyMatch(v::contains);
    }

    private static boolean isLoopbackUrl(String url) {
        try {
            return LOOPBACK.contains(URI.create(url).getHost());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
