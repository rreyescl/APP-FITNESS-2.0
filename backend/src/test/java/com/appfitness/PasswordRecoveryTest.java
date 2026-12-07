package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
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

/** REC-01 a REC-06: recuperación de contraseña con PostgreSQL real y correo capturado. Datos ficticios. */
class PasswordRecoveryTest extends IntegrationTest {
    static final String EMAIL = "recupera@example.test";
    static final String NEW_PASSWORD = "contrasena-recuperada-55"; // gitleaks:allow (contraseña ficticia de prueba)

    /** La solicitud se procesa en segundo plano (REC-05): se espera a que termine para comprobar sus efectos. */
    private MvcResult request(String email) throws Exception {
        MvcResult r = post("/api/v1/auth/password-recoveries", "{\"email\":\"" + email + "\"}");
        awaitMailIdle();
        return r;
    }

    private int confirm(String token, String password) throws Exception {
        return post("/api/v1/auth/password-recoveries/confirmations",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}").getResponse().getStatus();
    }

    private static String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString().replaceAll("\"correlationId\":\"[^\"]*\"", "\"correlationId\":\"X\"");
    }

    private int unusedRecoveryTokens() {
        return admin.queryForObject("SELECT count(*) FROM one_time_token WHERE purpose = 'PASSWORD_RECOVERY' AND used_at IS NULL", Integer.class);
    }

    @Test @DisplayName("REC-01 / REC-05 la solicitud responde igual para cuenta activa, pendiente, inexistente y correo mal formado; solo la activa recibe enlace")
    void uniformRequest() throws Exception {
        activeAccount(EMAIL);
        register("pendiente@example.test");
        lastToken(1);
        mail.clear();
        MvcResult active = request(EMAIL);
        MvcResult ghost = request("nadie@example.test");
        MvcResult pending = request("pendiente@example.test");
        MvcResult malformed = request("esto-no-es-un-correo");
        for (MvcResult other : List.of(ghost, pending, malformed)) {
            assertThat(other.getResponse().getStatus()).isEqualTo(active.getResponse().getStatus()).isEqualTo(202);
            assertThat(body(other)).isEqualTo(body(active));
            assertThat(other.getResponse().getHeaderNames()).containsExactlyInAnyOrderElementsOf(active.getResponse().getHeaderNames());
        }
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(mail.sent.get(0).to()).isEqualTo(EMAIL);
        assertThat(mail.sent.get(0).text()).contains("/reset-password#token=");
    }

    @Test @DisplayName("REC-02 confirmar cambia la contraseña, consume el enlace y solo se guarda su huella")
    void confirmChangesPassword() throws Exception {
        activeAccount(EMAIL);
        String oldHash = admin.queryForObject("SELECT password_hash FROM credential", String.class);
        request(EMAIL);
        String token = lastToken(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM one_time_token WHERE encode(token_hash,'escape') LIKE ?", Integer.class, "%" + token + "%")).isZero();
        assertThat(confirm(token, NEW_PASSWORD)).isEqualTo(204);
        assertThat(admin.queryForObject("SELECT password_hash FROM credential", String.class)).isNotEqualTo(oldHash).startsWith("{argon2id}");
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, NEW_PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(confirm(token, "otra-contrasena-valida-88")).as("un solo uso").isEqualTo(400); // gitleaks:allow (contraseña ficticia de prueba)
        assertThat(login(EMAIL, NEW_PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("REC-03 enlaces vencidos, alterados, de otro propósito o revocados no sirven; una contraseña inválida no gasta el enlace")
    void invalidTokens() throws Exception {
        activeAccount(EMAIL);
        request(EMAIL);
        String first = lastToken(1);
        assertThat(confirm(first + "x", NEW_PASSWORD)).as("alterado").isEqualTo(400);
        assertThat(confirm(first, "corta")).as("contraseña inválida").isEqualTo(400);
        assertThat(confirm(first, "password1234")).as("contraseña común").isEqualTo(400);
        assertThat(unusedRecoveryTokens()).as("no se gastó").isEqualTo(1);

        clock.advance(Duration.ofSeconds(61));
        request(EMAIL);
        String second = lastToken(2);
        assertThat(confirm(first, NEW_PASSWORD)).as("revocado por el enlace nuevo").isEqualTo(400);
        clock.advance(Duration.ofMinutes(61));
        assertThat(confirm(second, NEW_PASSWORD)).as("vencido (1 h)").isEqualTo(400);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).as("la contraseña no cambió").isEqualTo(200);

        // Un enlace de verificación no sirve para recuperar, y uno de recuperación no sirve para verificar.
        register("otra@example.test");
        String verification = lastToken(3);
        assertThat(confirm(verification, NEW_PASSWORD)).isEqualTo(400);
        clock.advance(Duration.ofSeconds(61));
        request(EMAIL);
        String recovery = lastToken(4);
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + recovery + "\"}").getResponse().getStatus()).isEqualTo(400);
    }

    @Test @DisplayName("REC-04 confirmar cierra todas las sesiones de la persona y no las de otras")
    void revokesSessions() throws Exception {
        activeAccount(EMAIL);
        activeAccount("vecina@example.test");
        Cookie one = login(EMAIL, PASSWORD).getResponse().getCookie("SESSION");
        Cookie two = login(EMAIL, PASSWORD).getResponse().getCookie("SESSION");
        Cookie neighbour = login("vecina@example.test", PASSWORD).getResponse().getCookie("SESSION");
        assertThat(mvc.perform(get("/api/v1/me").cookie(one)).andReturn().getResponse().getStatus()).isEqualTo(200);
        String personId = admin.queryForObject("SELECT id::text FROM person WHERE email_normalized = ?", String.class, EMAIL);
        assertThat(admin.queryForObject("SELECT count(*) FROM spring_session WHERE principal_name = ?", Integer.class, personId)).isEqualTo(2);

        mail.clear();
        request(EMAIL);
        assertThat(confirm(lastToken(1), NEW_PASSWORD)).isEqualTo(204);

        assertThat(mvc.perform(get("/api/v1/me").cookie(one)).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(get("/api/v1/me").cookie(two)).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(admin.queryForObject("SELECT count(*) FROM spring_session WHERE principal_name = ?", Integer.class, personId)).isZero();
        assertThat(mvc.perform(get("/api/v1/me").cookie(neighbour)).andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("REC-06 un GET sobre el enlace no consume el token")
    void getDoesNotConsume() throws Exception {
        activeAccount(EMAIL);
        request(EMAIL);
        String token = lastToken(1);
        mvc.perform(get("/api/v1/auth/password-recoveries/confirmations").param("token", token));
        mvc.perform(get("/api/v1/auth/password-recoveries").param("token", token));
        assertThat(unusedRecoveryTokens()).isEqualTo(1);
        assertThat(confirm(token, NEW_PASSWORD)).isEqualTo(204);
    }

    @Test @DisplayName("controles de frecuencia: intervalo mínimo, límite diario y recuperación a las 24 h")
    void rateLimits() throws Exception {
        activeAccount(EMAIL);
        request(EMAIL);
        request(EMAIL); // dentro del intervalo: sin enlace nuevo
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        for (int i = 0; i < 4; i++) { // enlaces 2 a 5
            clock.advance(Duration.ofSeconds(61));
            request(EMAIL);
        }
        lastToken(5);
        clock.advance(Duration.ofSeconds(61));
        request(EMAIL); // sexto del día
        awaitMailIdle();
        assertThat(mail.sent).hasSize(5);
        assertThat(unusedRecoveryTokens()).isEqualTo(1);
        clock.advance(Duration.ofHours(24));
        request(EMAIL);
        lastToken(6);
    }

    @Test @DisplayName("solicitudes simultáneas dejan exactamente un enlace válido")
    void concurrentRequests() throws Exception {
        activeAccount(EMAIL);
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 6; i++) jobs.add(() -> request(EMAIL).getResponse().getStatus());
        assertThat(parallel(jobs)).containsOnly(202);
        assertThat(unusedRecoveryTokens()).isEqualTo(1);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(confirm(lastToken(1), NEW_PASSWORD)).isEqualTo(204);
    }

    @Test @DisplayName("confirmaciones simultáneas del mismo enlace: una sola gana y su contraseña es la que queda")
    void concurrentConfirmations() throws Exception {
        activeAccount(EMAIL);
        request(EMAIL);
        String token = lastToken(1);
        List<String> passwords = List.of("recuperacion-candidata-uno-1", "recuperacion-candidata-dos-2", "recuperacion-candidata-tres-3");
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (String pw : passwords) jobs.add(() -> confirm(token, pw));
        List<Integer> results = parallel(jobs);
        assertThat(results.stream().filter(c -> c == 204).count()).isEqualTo(1);
        int winner = results.indexOf(204);
        for (int i = 0; i < passwords.size(); i++) {
            assertThat(login(EMAIL, passwords.get(i)).getResponse().getStatus()).isEqualTo(i == winner ? 200 : 401);
        }
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(admin.queryForObject("SELECT count(*) FROM credential", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("auditoría: eventos de recuperación solo para cuentas reales y sin correo ni tokens")
    void audit() throws Exception {
        activeAccount(EMAIL);
        request("nadie@example.test");
        awaitMailIdle();
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action LIKE 'PASSWORD_%'", Integer.class)).isZero();
        request(EMAIL);
        String token = lastToken(1);
        confirm(token, NEW_PASSWORD);
        List<String> actions = admin.queryForList("SELECT action FROM audit_event WHERE action LIKE 'PASSWORD_%' ORDER BY id", String.class);
        assertThat(actions).containsExactly("PASSWORD_RECOVERY_REQUESTED", "PASSWORD_RECOVERED");
        String all = admin.queryForList("SELECT audit_event::text FROM audit_event", String.class).toString();
        assertThat(all).doesNotContain("example.test").doesNotContain(token).doesNotContain(NEW_PASSWORD);
    }
}
