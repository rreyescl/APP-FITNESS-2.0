package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/**
 * R-03, decisión aprobada el 2026-12-06: el enlace ORIGINAL de verificación exige la contraseña con la que se inició el
 * registro. El enlace reanudado (D-034) sigue exigiendo una contraseña nueva. PostgreSQL real, datos ficticios.
 */
class OriginalLinkVerificationTest extends IntegrationTest {
    static final String EMAIL = "titular@example.test";
    static final String WRONG = "no-es-la-contrasena-1"; // gitleaks:allow (contraseña ficticia de prueba)
    static final String ATTACKER = "clave-del-tercero-fraude"; // gitleaks:allow (contraseña ficticia de prueba)
    static final String OWN = "clave-propia-del-titular"; // gitleaks:allow (contraseña ficticia de prueba)

    private MvcResult verify(String token, String password) throws Exception {
        String body = password == null ? "{\"token\":\"" + token + "\"}" : "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}";
        return post("/api/v1/auth/email-verifications", body);
    }

    private MvcResult verifyResumed(String token, String newPassword, String password) throws Exception {
        return post("/api/v1/auth/email-verifications",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + newPassword + "\",\"password\":\"" + password + "\"}");
    }

    private String status() { return admin.queryForObject("SELECT status FROM person WHERE email_normalized = ?", String.class, EMAIL); }

    private int attempts() { return admin.queryForObject("SELECT failed_attempts FROM one_time_token WHERE purpose = 'EMAIL_VERIFICATION' ORDER BY created_at DESC LIMIT 1", Integer.class); }

    private int audited(String action) { return admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = ?", Integer.class, action); }

    @Test @DisplayName("contraseña correcta: verifica, activa la cuenta y el perfil de profesor; el enlace queda consumido")
    void correctPassword() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        assertThat(verify(token, PASSWORD).getResponse().getStatus()).isEqualTo(204);
        assertThat(status()).isEqualTo("ACTIVE");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);
        assertThat(audited("EMAIL_VERIFIED")).isEqualTo(1);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        // Reutilizar el enlace no sirve, ni siquiera con la contraseña correcta.
        MvcResult again = verify(token, PASSWORD);
        assertThat(again.getResponse().getStatus()).isEqualTo(400);
        assertThat(again.getResponse().getContentAsString()).contains("token_invalid");
    }

    @Test @DisplayName("contraseña incorrecta o ausente: no verifica, la cuenta sigue pendiente y no puede iniciar sesión")
    void wrongPasswordKeepsPending() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        MvcResult wrong = verify(token, WRONG);
        assertThat(wrong.getResponse().getStatus()).isEqualTo(400);
        assertThat(wrong.getResponse().getContentAsString()).contains("verification_password_invalid");
        MvcResult missing = verify(token, null);
        assertThat(missing.getResponse().getStatus()).isEqualTo(400);
        assertThat(missing.getResponse().getContentAsString()).contains("password_required");
        assertThat(status()).isEqualTo("PENDING");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isZero();
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(audited("EMAIL_VERIFIED")).isZero();
        // Los intentos fallidos van al registro técnico (en el enlace), no a la auditoría de negocio.
        assertThat(attempts()).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE outcome = 'FAILURE' AND action LIKE '%VERIF%'", Integer.class)).isZero();
        // Un error tipográfico no gasta el enlace: con la contraseña correcta funciona.
        assertThat(verify(token, PASSWORD).getResponse().getStatus()).isEqualTo(204);
        assertThat(status()).isEqualTo("ACTIVE");
    }

    @Test @DisplayName("al agotar los intentos el enlace se invalida: ni siquiera la contraseña correcta activa la cuenta")
    void maxAttemptsInvalidatesToken() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        for (int i = 0; i < 5; i++) assertThat(verify(token, WRONG + i).getResponse().getContentAsString()).contains("verification_password_invalid");
        MvcResult after = verify(token, PASSWORD);
        assertThat(after.getResponse().getContentAsString()).contains("token_invalid");
        assertThat(status()).isEqualTo("PENDING");
        assertThat(attempts()).isEqualTo(5);
        // El titular puede continuar: un registro nuevo le envía un enlace reanudado (D-034).
        clock.advance(Duration.ofSeconds(61));
        register(EMAIL);
        String resumed = lastToken(2);
        assertThat(verifyResumed(resumed, OWN, "").getResponse().getStatus()).isEqualTo(204);
        assertThat(login(EMAIL, OWN).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("tercero que registró el correo: el titular no puede activar con el enlace original sin la contraseña del tercero, y se queda con su propia contraseña tras reanudar")
    void attackerScenario() throws Exception {
        post("/api/v1/auth/registrations", "{\"email\":\"" + EMAIL + "\",\"displayName\":\"Tercero\",\"password\":\"" + ATTACKER + "\",\"acceptTerms\":true}");
        String original = lastToken(1);
        // El titular abre el enlace original y prueba su propia contraseña: no funciona y la cuenta no se activa.
        assertThat(verify(original, OWN).getResponse().getContentAsString()).contains("verification_password_invalid");
        assertThat(status()).isEqualTo("PENDING");
        assertThat(login(EMAIL, ATTACKER).getResponse().getStatus()).as("el tercero no puede entrar").isEqualTo(401);
        // El titular se registra de nuevo: el enlace original queda revocado y recibe uno reanudado.
        clock.advance(Duration.ofSeconds(61));
        register(EMAIL);
        String resumed = lastToken(2);
        assertThat(verify(original, ATTACKER).getResponse().getContentAsString()).as("el enlace original ya no sirve").contains("token_invalid");
        // En el enlace reanudado se exige contraseña nueva; dar la del tercero como «password» no evita ese paso.
        MvcResult noNew = post("/api/v1/auth/email-verifications", "{\"token\":\"" + resumed + "\",\"password\":\"" + ATTACKER + "\"}");
        assertThat(noNew.getResponse().getContentAsString()).contains("new_password_required");
        assertThat(status()).isEqualTo("PENDING");
        assertThat(verifyResumed(resumed, OWN, ATTACKER).getResponse().getStatus()).isEqualTo(204);
        assertThat(login(EMAIL, ATTACKER).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, OWN).getResponse().getStatus()).isEqualTo(200);
        assertThat(admin.queryForObject("SELECT display_name FROM person WHERE email_normalized = ?", String.class, EMAIL)).isEqualTo("Tercero");
    }

    @Test @DisplayName("la consulta del enlace sigue indicando qué tipo de enlace es, sin consumirlo")
    void lookupUnchanged() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        assertThat(post("/api/v1/auth/email-verifications/lookups", "{\"token\":\"" + token + "\"}").getResponse().getContentAsString())
                .contains("\"requiresNewPassword\":false");
        assertThat(attempts()).isZero();
        assertThat(verify(token, PASSWORD).getResponse().getStatus()).isEqualTo(204);
    }

    @Test @DisplayName("concurrencia: intentos simultáneos correctos y erróneos con el mismo enlace dan una sola activación")
    void concurrentMixedAttempts() throws Exception {
        for (int round = 0; round < 5; round++) {
            clean();
            register(EMAIL);
            String token = lastToken(1);
            List<Callable<Integer>> jobs = new ArrayList<>();
            for (int i = 0; i < 3; i++) jobs.add(() -> verify(token, PASSWORD).getResponse().getStatus());
            for (int i = 0; i < 3; i++) { int k = i; jobs.add(() -> verify(token, WRONG + k).getResponse().getStatus()); }
            List<Integer> r = parallel(jobs);
            assertThat(r.subList(0, 3).stream().filter(c -> c == 204).count()).as("una sola verificación correcta gana").isEqualTo(1);
            assertThat(r.subList(3, 6)).containsOnly(400);
            assertThat(status()).isEqualTo("ACTIVE");
            assertThat(audited("EMAIL_VERIFIED")).isEqualTo(1);
            assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);
            assertThat(admin.queryForObject("SELECT count(*) FROM one_time_token WHERE used_at IS NULL", Integer.class)).isZero();
        }
    }

    @Test @DisplayName("concurrencia: muchos intentos erróneos simultáneos no superan el máximo ni activan la cuenta")
    void concurrentWrongAttempts() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 10; i++) { int k = i; jobs.add(() -> verify(token, WRONG + k).getResponse().getStatus()); }
        assertThat(parallel(jobs)).containsOnly(400);
        assertThat(attempts()).isEqualTo(5);
        assertThat(status()).isEqualTo("PENDING");
        assertThat(verify(token, PASSWORD).getResponse().getContentAsString()).contains("token_invalid");
    }
}
