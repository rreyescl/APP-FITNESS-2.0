package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** R-03: una cuenta pendiente de verificación nunca se sustituye ni se modifica por un nuevo registro. */
class PendingAccountTest extends IntegrationTest {
    static final String EMAIL = "pendiente@example.test";
    static final String ATTACKER_PASSWORD = "clave-del-segundo-intento-99";

    private String verifyJson(String token) { return "{\"token\":\"" + token + "\"}"; }

    static final String NEW_PASSWORD = "clave-nueva-del-titular-77";

    /** Enlace original: exige la contraseña con la que se inició el registro (R-03, decisión aprobada). */
    private int verify(String token) throws Exception {
        return verifyOriginal(token, PASSWORD);
    }

    private int verifyOriginal(String token, String password) throws Exception {
        return post("/api/v1/auth/email-verifications",
                "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}").getResponse().getStatus();
    }

    /** Verificación de un enlace reanudado: exige fijar una contraseña nueva (D-034). */
    private int verifyWith(String token, String newPassword) throws Exception {
        return post("/api/v1/auth/email-verifications",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + newPassword + "\"}").getResponse().getStatus();
    }

    private static String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString().replaceAll("\"correlationId\":\"[^\"]*\"", "\"correlationId\":\"X\"");
    }

    private int unusedTokens() {
        return admin.queryForObject("SELECT count(*) FROM one_time_token WHERE used_at IS NULL", Integer.class);
    }

    @Test @DisplayName("R03-01 un segundo registro no cambia credenciales; reanudar exige contraseña nueva y las anteriores dejan de servir")
    void secondRegistrationKeepsCredentials() throws Exception {
        register(EMAIL);
        String hash = admin.queryForObject("SELECT password_hash FROM credential", String.class);
        String updated = admin.queryForObject("SELECT updated_at::text FROM person", String.class);
        clock.advance(Duration.ofMinutes(5));
        MvcResult second = post("/api/v1/auth/registrations",
                "{\"email\":\"" + EMAIL + "\",\"displayName\":\"Impostor\",\"password\":\"" + ATTACKER_PASSWORD + "\",\"acceptTerms\":true}");
        assertThat(second.getResponse().getStatus()).isEqualTo(202);
        assertThat(admin.queryForObject("SELECT password_hash FROM credential", String.class)).isEqualTo(hash);
        assertThat(admin.queryForObject("SELECT display_name FROM person", String.class)).isEqualTo("Ana Ficticia");
        assertThat(admin.queryForObject("SELECT updated_at::text FROM person", String.class)).isEqualTo(updated);
        assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM terms_acceptance", Integer.class)).isEqualTo(1);

        // Hasta verificar nadie entra, ni con la contraseña original ni con la del segundo intento.
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, ATTACKER_PASSWORD).getResponse().getStatus()).isEqualTo(401);
        // Reanudar exige fijar una contraseña nueva (cierra R-03). Sin ella, o con una inválida, el enlace no se gasta.
        String token = lastToken(2);
        assertThat(post("/api/v1/auth/email-verifications", verifyJson(token)).getResponse().getContentAsString()).contains("new_password_required");
        assertThat(verifyWith(token, "corta")).isEqualTo(400);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("PENDING");
        assertThat(verifyWith(token, NEW_PASSWORD)).isEqualTo(204);
        // Ninguna de las contraseñas anteriores sirve. Solo la nueva.
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, ATTACKER_PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, NEW_PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("R03-02 reanudar: enlace nuevo invalida el anterior; dentro del intervalo mínimo no se emite otro")
    void resumeAndRevoke() throws Exception {
        register(EMAIL);
        String first = lastToken(1);
        register(EMAIL); // dentro del intervalo mínimo: no hay enlace nuevo
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(unusedTokens()).isEqualTo(1);

        clock.advance(Duration.ofSeconds(61));
        register(EMAIL);
        String second = lastToken(2);
        assertThat(second).isNotEqualTo(first);
        assertThat(unusedTokens()).isEqualTo(1);
        assertThat(verify(first)).as("el enlace anterior quedó revocado").isEqualTo(400);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("PENDING");
        assertThat(verifyWith(second, NEW_PASSWORD)).isEqualTo(204);
        assertThat(verifyWith(second, NEW_PASSWORD)).as("un enlace usado no sirve").isEqualTo(400);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'ACCOUNT_VERIFICATION_RESENT'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("R03-03 un enlace vencido no verifica y el titular puede pedir otro")
    void expiredThenResume() throws Exception {
        register(EMAIL);
        String old = lastToken(1);
        clock.advance(Duration.ofHours(25));
        assertThat(verify(old)).isEqualTo(400);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("PENDING");
        register(EMAIL);
        String fresh = lastToken(2);
        assertThat(verifyWith(fresh, NEW_PASSWORD)).isEqualTo(204);
        assertThat(login(EMAIL, NEW_PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
    }

    @Test @DisplayName("R03-04 límite diario de reenvíos y recuperación tras 24 horas")
    void dailyLimit() throws Exception {
        register(EMAIL); // token 1
        for (int i = 0; i < 4; i++) { // tokens 2 a 5
            clock.advance(Duration.ofSeconds(61));
            register(EMAIL);
        }
        lastToken(5);
        assertThat(mail.sent).hasSize(5);
        clock.advance(Duration.ofSeconds(61));
        register(EMAIL); // sexto intento en el día: sin enlace
        awaitMailIdle();
        assertThat(mail.sent).hasSize(5);
        clock.advance(Duration.ofHours(24));
        register(EMAIL);
        lastToken(6);
    }

    @Test @DisplayName("R03-05 la respuesta no revela si el correo es nuevo, pendiente o verificado")
    void uniformResponses() throws Exception {
        MvcResult fresh = register("nuevo@example.test");
        register(EMAIL);
        MvcResult pending = register(EMAIL);
        activeAccount("activo@example.test");
        MvcResult active = register("activo@example.test");
        assertThat(pending.getResponse().getStatus()).isEqualTo(fresh.getResponse().getStatus());
        assertThat(active.getResponse().getStatus()).isEqualTo(fresh.getResponse().getStatus());
        assertThat(body(pending)).isEqualTo(body(fresh));
        assertThat(body(active)).isEqualTo(body(fresh));
        assertThat(pending.getResponse().getHeaderNames()).containsExactlyInAnyOrderElementsOf(fresh.getResponse().getHeaderNames());
    }

    @Test @DisplayName("R03-06 registros simultáneos del mismo correo nuevo: una cuenta, un enlace válido, sin sustitución")
    void concurrentNewRegistrations() throws Exception {
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String pw = "clave-simultanea-numero-" + i;
            jobs.add(() -> post("/api/v1/auth/registrations", registrationJson(EMAIL, pw)).getResponse().getStatus());
        }
        assertThat(parallel(jobs)).containsOnly(202);
        assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM credential", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM terms_acceptance", Integer.class)).isEqualTo(1);
        assertThat(unusedTokens()).isEqualTo(1);
        lastToken(1);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        // La contraseña guardada es la de uno solo de los intentos y no cambia después.
        String hash = admin.queryForObject("SELECT password_hash FROM credential", String.class);
        post("/api/v1/auth/registrations", registrationJson(EMAIL, ATTACKER_PASSWORD));
        assertThat(admin.queryForObject("SELECT password_hash FROM credential", String.class)).isEqualTo(hash);
    }

    @Test @DisplayName("R03-07 reenvíos simultáneos sobre una cuenta pendiente: exactamente un enlace válido")
    void concurrentResends() throws Exception {
        register(EMAIL);
        lastToken(1);
        clock.advance(Duration.ofSeconds(61));
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 6; i++) jobs.add(() -> register(EMAIL).getResponse().getStatus());
        assertThat(parallel(jobs)).containsOnly(202);
        assertThat(unusedTokens()).isEqualTo(1);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(2);
        assertThat(verifyWith(lastToken(2), NEW_PASSWORD)).isEqualTo(204);
    }

    @Test @DisplayName("R03-08 verificación simultánea con un nuevo registro: integridad conservada")
    void verifyRacingWithRegistration() throws Exception {
        for (int round = 0; round < 8; round++) {
            clean();
            register(EMAIL);
            String token = lastToken(1);
            clock.advance(Duration.ofSeconds(61));
            List<Callable<Integer>> jobs = List.of(
                    () -> verify(token),
                    () -> post("/api/v1/auth/registrations", registrationJson(EMAIL, ATTACKER_PASSWORD)).getResponse().getStatus());
            List<Integer> r = parallel(jobs);
            assertThat(r.get(1)).isEqualTo(202);
            assertThat(r.get(0)).isIn(204, 400);

            assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).isEqualTo(1);
            assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isLessThanOrEqualTo(1);
            assertThat(unusedTokens()).isLessThanOrEqualTo(1);
            assertThat(admin.queryForObject("SELECT display_name FROM person", String.class)).isEqualTo("Ana Ficticia");
            String valid;
            if (r.get(0) == 400) {
                // El registro revocó el enlace antes de usarse. Se completa con el enlace reanudado, que exige contraseña nueva.
                assertThat(verifyWith(lastToken(2), NEW_PASSWORD)).isEqualTo(204);
                valid = NEW_PASSWORD;
            } else {
                valid = PASSWORD; // la verificación original ganó la carrera: la cuenta conserva su contraseña
            }
            assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("ACTIVE");
            assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);
            assertThat(login(EMAIL, ATTACKER_PASSWORD).getResponse().getStatus()).isEqualTo(401);
            assertThat(login(EMAIL, valid).getResponse().getStatus()).isEqualTo(200);
            String other = valid.equals(PASSWORD) ? NEW_PASSWORD : PASSWORD;
            assertThat(login(EMAIL, other).getResponse().getStatus()).isEqualTo(401);
        }
    }

    @Test @DisplayName("R03-09 cuenta nueva normal: verifica con la contraseña del registro, sin contraseña nueva, y conserva la suya aunque se envíe otra")
    void normalVerificationUnchanged() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        MvcResult lookup = post("/api/v1/auth/email-verifications/lookups", verifyJson(token));
        assertThat(lookup.getResponse().getContentAsString()).contains("\"requiresNewPassword\":false");
        assertThat(admin.queryForObject("SELECT count(*) FROM one_time_token WHERE used_at IS NULL", Integer.class)).as("consultar no consume").isEqualTo(1);
        // El enlace original exige la contraseña del registro (R-03); una «contraseña nueva» se ignora y no la sustituye.
        assertThat(verifyWith(token, NEW_PASSWORD)).as("sin la contraseña del registro no verifica").isEqualTo(400);
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD
                + "\",\"newPassword\":\"" + NEW_PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(204);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(EMAIL, NEW_PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'PASSWORD_SET_ON_VERIFICATION'", Integer.class)).isZero();
    }

    @Test @DisplayName("R03-10 el enlace reanudado se identifica, vence, es de un solo uso y se consulta sin gastarlo")
    void resumedLinkIdentified() throws Exception {
        register(EMAIL);
        clock.advance(Duration.ofSeconds(61));
        register(EMAIL);
        String token = lastToken(2);
        assertThat(admin.queryForObject("SELECT requires_new_password FROM one_time_token WHERE used_at IS NULL", Boolean.class)).isTrue();
        assertThat(mail.sent.stream().anyMatch(m -> m.text().contains("resume=1"))).isTrue();
        assertThat(post("/api/v1/auth/email-verifications/lookups", verifyJson(token)).getResponse().getContentAsString())
                .contains("\"requiresNewPassword\":true");
        assertThat(post("/api/v1/auth/email-verifications/lookups", verifyJson(token + "x")).getResponse().getStatus()).isEqualTo(400);
        clock.advance(Duration.ofHours(25));
        assertThat(verifyWith(token, NEW_PASSWORD)).as("vencido").isEqualTo(400);
        assertThat(post("/api/v1/auth/email-verifications/lookups", verifyJson(token)).getResponse().getStatus()).isEqualTo(400);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("PENDING");
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'PASSWORD_SET_ON_VERIFICATION'", Integer.class)).isZero();
    }

    @Test @DisplayName("R03-11 dos verificaciones simultáneas del mismo enlace reanudado: solo una gana y su contraseña es la que queda")
    void concurrentResumedVerifications() throws Exception {
        register(EMAIL);
        clock.advance(Duration.ofSeconds(61));
        register(EMAIL);
        String token = lastToken(2);
        List<String> passwords = List.of("contrasena-candidata-uno-1", "contrasena-candidata-dos-2", "contrasena-candidata-tres-3");
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (String pw : passwords) jobs.add(() -> verifyWith(token, pw));
        List<Integer> results = parallel(jobs);
        assertThat(results.stream().filter(c -> c == 204).count()).isEqualTo(1);
        assertThat(results.stream().filter(c -> c == 400).count()).isEqualTo(passwords.size() - 1);
        int winner = results.indexOf(204);
        for (int i = 0; i < passwords.size(); i++) {
            assertThat(login(EMAIL, passwords.get(i)).getResponse().getStatus()).as(passwords.get(i)).isEqualTo(i == winner ? 200 : 401);
        }
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'PASSWORD_SET_ON_VERIFICATION'", Integer.class)).isEqualTo(1);
    }
}
