package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * ENV-01, ENV-02, ENV-12 y MAIL-03: arranques reales (la aplicación completa) que deben fallar antes de abrir ninguna
 * conexión, con un mensaje que nombra la propiedad pero nunca muestra su valor. Datos ficticios.
 */
@ExtendWith(OutputCaptureExtension.class)
class StartupSafetyTest {
    private static final String GOOD_APP_PW = "app-ficticia-9f3k2m1z";
    private static final String GOOD_MIG_PW = "migrador-ficticia-7q8w6e5r";

    private List<String> base() {
        List<String> p = new ArrayList<>(List.of(
                "spring.datasource.url=jdbc:postgresql://localhost:5432/af_none",
                "spring.datasource.username=af_app", "spring.datasource.password=" + GOOD_APP_PW,
                "spring.flyway.user=af_migrator", "spring.flyway.password=" + GOOD_MIG_PW,
                "spring.main.banner-mode=off", "spring.main.web-application-type=none"));
        return p;
    }

    private Throwable startFailure(List<String> props, String... profiles) {
        return org.assertj.core.api.Assertions.catchThrowable(() -> new SpringApplicationBuilder(AppFitnessApplication.class)
                .web(WebApplicationType.NONE).profiles(profiles)
                // Como argumentos de línea de comandos: tienen la máxima precedencia, por encima de los archivos de configuración.
                .run(props.stream().map(p -> "--" + p).toArray(String[]::new)).close());
    }

    private static String message(Throwable t) {
        StringBuilder sb = new StringBuilder();
        for (Throwable c = t; c != null; c = c.getCause()) sb.append(c.getMessage()).append('\n');
        return sb.toString();
    }

    @Test @DisplayName("ENV-01 sin secretos o cuentas no arranca y no muestra valores")
    void missingSecrets(CapturedOutput out) {
        List<String> props = base();
        props.removeIf(p -> p.startsWith("spring.datasource.password=") || p.startsWith("spring.flyway.password="));
        props.add("spring.datasource.password=");
        props.add("spring.flyway.password=");
        Throwable t = startFailure(props);
        assertThat(t).isNotNull();
        assertThat(message(t)).contains("falta spring.datasource.password").contains("falta spring.flyway.password");
        assertThat(message(t) + out).doesNotContain(GOOD_APP_PW).doesNotContain(GOOD_MIG_PW);
    }

    @Test @DisplayName("ENV-01 variable de entorno sin definir (marcador sin resolver) también falla con mensaje claro")
    void unresolvedPlaceholder() {
        List<String> props = base();
        props.removeIf(p -> p.startsWith("spring.datasource.password="));
        props.add("spring.datasource.password=${AF_VARIABLE_QUE_NO_EXISTE}");
        Throwable t = startFailure(props);
        assertThat(message(t)).contains("spring.datasource.password");
    }

    @Test @DisplayName("ENV-02 valores de plantilla o débiles no arrancan y el valor no aparece en el mensaje ni en el log")
    void templateValues(CapturedOutput out) {
        for (String bad : List.of("CAMBIAR_APP", "changeme123", "password", "<tu-clave-aqui>", "corta")) {
            List<String> props = base();
            props.removeIf(p -> p.startsWith("spring.datasource.password="));
            props.add("spring.datasource.password=" + bad);
            Throwable t = startFailure(props);
            assertThat(t).as(bad).isNotNull();
            assertThat(message(t)).contains("valor de plantilla o demasiado débil");
            assertThat(message(t) + out).as(bad).doesNotContain("=" + bad);
        }
    }

    @Test @DisplayName("DB-02 la misma cuenta para la aplicación y las migraciones no arranca")
    void sameAccount() {
        List<String> props = base();
        props.removeIf(p -> p.startsWith("spring.flyway.user="));
        props.add("spring.flyway.user=af_app");
        assertThat(message(startFailure(props))).contains("deben ser distintas");
    }

    @Test @DisplayName("ENV-12 cookies no seguras fuera del perfil local no arrancan")
    void insecureCookieOutsideLocal() {
        List<String> props = base();
        props.add("af.session.cookie-secure=false");
        assertThat(message(startFailure(props))).contains("solo se permite con el perfil local");
        assertThat(message(startFailure(props, "https"))).contains("solo se permite con el perfil local");
    }

    @Test @DisplayName("ENV-03 / ENV-12 el perfil local solo escucha en la interfaz local")
    void localProfileMustBeLoopback() {
        List<String> props = base();
        props.add("server.address=0.0.0.0");
        props.add("af.session.cookie-secure=false");
        assertThat(message(startFailure(props, "local"))).contains("solo en la interfaz local");
    }

    @Test @DisplayName("MAIL-03 un servidor de correo no local no arranca en perfiles locales")
    void nonLocalMailInLocalProfiles() {
        for (String profile : List.of("local", "https")) {
            List<String> props = base();
            props.add("server.address=127.0.0.1");
            props.add("spring.mail.host=smtp.proveedor-real.example");
            props.add("af.public-base-url=https://localhost:8443");
            if (profile.equals("local")) props.add("af.session.cookie-secure=false");
            assertThat(message(startFailure(props, profile))).as(profile).contains("servidor de correo debe ser local");
        }
    }

    @Test @DisplayName("el perfil https exige URL pública con https")
    void httpsProfileRequiresHttpsUrl() {
        List<String> props = base();
        props.add("af.public-base-url=http://192.168.1.50:8080");
        assertThat(message(startFailure(props, "https"))).contains("https://");
    }

    @Test @DisplayName("una configuración válida pasa la verificación (falla después, por la base inexistente, no por seguridad)")
    void validConfigurationPassesSafetyCheck() {
        Throwable t = startFailure(base());
        assertThat(message(t)).doesNotContain("Arranque rechazado");
    }
}
