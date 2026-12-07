package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.MvcResult;

/** Casos AUT, SES, APP, AUD, DB e ISO del plan de pruebas del Incremento 1. Datos ficticios. */
class IdentityFlowTest extends IntegrationTest {
    static final String EMAIL = "ana@example.test";

    private static String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString().replaceAll("\"correlationId\":\"[^\"]*\"", "\"correlationId\":\"X\"");
    }

    @Test @DisplayName("AUT-01 registro crea cuenta pendiente, un correo y guarda solo el verificador")
    void aut01() throws Exception {
        MvcResult r = register(EMAIL);
        assertThat(r.getResponse().getStatus()).isEqualTo(202);
        lastToken(1);
        assertThat(mail.sent).hasSize(1);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("PENDING");
        String hash = admin.queryForObject("SELECT password_hash FROM credential", String.class);
        assertThat(hash).startsWith("{argon2id}").doesNotContain(PASSWORD);
        assertThat(admin.queryForObject("SELECT count(*) FROM terms_acceptance WHERE version = 'terms-2026-12-ficticio-v1'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("AUT-02 registro con correo existente responde igual y no duplica")
    void aut02() throws Exception {
        activeAccount(EMAIL);
        MvcResult fresh = register("otra@example.test");
        MvcResult dup = register(EMAIL);
        assertThat(dup.getResponse().getStatus()).isEqualTo(fresh.getResponse().getStatus());
        assertThat(body(dup)).isEqualTo(body(fresh));
        assertThat(admin.queryForObject("SELECT count(*) FROM person WHERE email_normalized = ?", Integer.class, EMAIL)).isEqualTo(1);
    }

    @Test @DisplayName("AUT-03 cuenta sin verificar no accede, con la respuesta uniforme")
    void aut03() throws Exception {
        register(EMAIL);
        MvcResult r = login(EMAIL, PASSWORD);
        assertThat(r.getResponse().getStatus()).isEqualTo(401);
        assertThat(r.getResponse().getCookie("SESSION")).isNull();
        assertThat(body(r)).contains("invalid_credentials");
    }

    @Test @DisplayName("AUT-04 token vencido, usado o alterado se rechaza y solo se guarda su huella")
    void aut04() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM one_time_token WHERE encode(token_hash,'escape') LIKE ?", Integer.class, "%" + token + "%")).isZero();
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "x\"}").getResponse().getStatus()).isEqualTo(400);
        clock.advance(Duration.ofHours(25));
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(400);
        clock.reset();
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(204);
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(400);
    }

    @Test @DisplayName("AUT-05 verificar activa la cuenta y el perfil de profesor; un GET no consume el token")
    void aut05() throws Exception {
        register(EMAIL);
        String token = lastToken(1);
        mvc.perform(get("/api/v1/auth/email-verifications").param("token", token));
        assertThat(admin.queryForObject("SELECT count(*) FROM one_time_token WHERE used_at IS NULL", Integer.class)).isEqualTo(1);
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(204);
        assertThat(admin.queryForObject("SELECT status FROM person", String.class)).isEqualTo("ACTIVE");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("AUT-06 / SES-06 acceso correcto, /me y cierre de sesión invalida en el servidor")
    void aut06() throws Exception {
        activeAccount(EMAIL);
        MvcResult l = login(EMAIL, PASSWORD);
        assertThat(l.getResponse().getStatus()).isEqualTo(200);
        Cookie session = l.getResponse().getCookie("SESSION");
        assertThat(session).isNotNull();
        MvcResult me = mvc.perform(get("/api/v1/me").cookie(session)).andReturn();
        assertThat(me.getResponse().getStatus()).isEqualTo(200);
        assertThat(me.getResponse().getContentAsString()).contains("TEACHER").doesNotContain(EMAIL);
        MvcResult out = csrfDelete(session);
        assertThat(out.getResponse().getStatus()).isEqualTo(204);
        assertThat(mvc.perform(get("/api/v1/me").cookie(session)).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    private MvcResult csrfDelete(Cookie session) throws Exception {
        return mvc.perform(csrf(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/auth/sessions/current")).cookie(session)).andReturn();
    }

    @Test @DisplayName("AUT-07 cuenta inexistente y contraseña errónea dan la misma respuesta")
    void aut07() throws Exception {
        activeAccount(EMAIL);
        MvcResult wrong = login(EMAIL, "otra-contrasena-larga-1");
        MvcResult ghost = login("nadie@example.test", "otra-contrasena-larga-1");
        assertThat(wrong.getResponse().getStatus()).isEqualTo(401);
        assertThat(ghost.getResponse().getStatus()).isEqualTo(401);
        assertThat(body(ghost)).isEqualTo(body(wrong));
    }

    @Test @DisplayName("AUT-08 retardo progresivo desde el quinto fallo, también para cuentas inexistentes, sin bloqueo permanente")
    void aut08() throws Exception {
        activeAccount(EMAIL);
        for (int i = 0; i < 5; i++) {
            assertThat(login(EMAIL, "mala-contrasena-" + i + "-xx").getResponse().getStatus()).isEqualTo(401);
        }
        MvcResult blocked = login(EMAIL, PASSWORD);
        assertThat(blocked.getResponse().getStatus()).isEqualTo(429);
        assertThat(blocked.getResponse().getHeader("Retry-After")).isNotNull();
        for (int i = 0; i < 5; i++) login("fantasma@example.test", "mala-contrasena-" + i + "-xx");
        assertThat(login("fantasma@example.test", "mala-contrasena-9-xx").getResponse().getStatus()).isEqualTo(429);
        clock.advance(Duration.ofMinutes(20));
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action LIKE '%FAIL%'", Integer.class)).isZero();
    }

    @Test @DisplayName("AUT-09 política de contraseñas")
    void aut09() throws Exception {
        assertThat(post("/api/v1/auth/registrations", registrationJson(EMAIL, "corta123")).getResponse().getContentAsString()).contains("password_too_short");
        assertThat(post("/api/v1/auth/registrations", registrationJson(EMAIL, "password1234")).getResponse().getContentAsString()).contains("password_too_common");
        assertThat(post("/api/v1/auth/registrations", registrationJson(EMAIL, "solo letras largas sin simbolos")).getResponse().getStatus()).isEqualTo(202);
    }

    @Test @DisplayName("AUT-10 un verificador antiguo se recifra con Argon2id al iniciar sesión")
    void aut10() throws Exception {
        activeAccount(EMAIL);
        String bcrypt = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(PASSWORD);
        admin.update("UPDATE credential SET password_hash = ?", "{bcrypt}" + bcrypt);
        assertThat(login(EMAIL, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(admin.queryForObject("SELECT password_hash FROM credential", String.class)).startsWith("{argon2id}");
    }

    @Test @DisplayName("AUT-11 el correo se normaliza")
    void aut11() throws Exception {
        post("/api/v1/auth/registrations", registrationJson("  Ana@Example.TEST ", PASSWORD));
        String token = lastToken(1);
        post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}");
        assertThat(login("ana@example.test", PASSWORD).getResponse().getStatus()).isEqualTo(200);
        register("ANA@example.test");
        assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("SES-04 / SES-05 / SES-07 sesión nueva al autenticar, cookie protegida y cookie inventada rechazada")
    void sessions() throws Exception {
        activeAccount(EMAIL);
        MvcResult first = login(EMAIL, PASSWORD);
        Cookie a = first.getResponse().getCookie("SESSION");
        String setCookie = first.getResponse().getHeaders("Set-Cookie").stream().filter(h -> h.startsWith("SESSION=")).findFirst().orElseThrow();
        assertThat(setCookie).contains("HttpOnly").contains("SameSite=Lax").contains("Secure");
        MvcResult second = login(EMAIL, PASSWORD, a);
        Cookie b = second.getResponse().getCookie("SESSION");
        assertThat(b).isNotNull();
        assertThat(b.getValue()).isNotEqualTo(a.getValue());
        assertThat(mvc.perform(get("/api/v1/me").cookie(a)).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(get("/api/v1/me").cookie(b)).andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(get("/api/v1/me").cookie(new Cookie("SESSION", "aW52ZW50YWRh"))).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test @DisplayName("APP-01 / APP-04 / APP-06 CSRF, errores estándar y CORS desactivado")
    void api() throws Exception {
        MvcResult noCsrf = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/registrations")
                .contentType("application/json").content(registrationJson(EMAIL, PASSWORD))).andReturn();
        assertThat(noCsrf.getResponse().getStatus()).isEqualTo(403);
        assertThat(noCsrf.getResponse().getContentAsString()).contains("csrf_invalid");
        MvcResult bad = post("/api/v1/auth/registrations", "{no es json");
        assertThat(bad.getResponse().getStatus()).isEqualTo(400);
        assertThat(bad.getResponse().getContentType()).contains("problem+json");
        assertThat(bad.getResponse().getContentAsString()).contains("malformed_request").doesNotContain("Exception").doesNotContain("at com.");
        MvcResult csrfCookie = mvc.perform(get("/api/v1/auth/csrf")).andReturn();
        assertThat(csrfCookie.getResponse().getCookie("XSRF-TOKEN")).isNotNull();
        MvcResult cors = mvc.perform(options("/api/v1/auth/sessions").header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "POST")).andReturn();
        assertThat(cors.getResponse().getHeader("Access-Control-Allow-Origin")).isNull();
    }

    @Test @DisplayName("ISO-12 / ISO-14 solo los endpoints públicos esperados; todo lo demás exige sesión")
    void denyByDefault() throws Exception {
        for (String path : List.of("/api/v1/me", "/api/v1/teacher/students", "/api/v1/cualquier-cosa", "/actuator/env")) {
            assertThat(mvc.perform(get(path)).andReturn().getResponse().getStatus()).as(path).isEqualTo(401);
        }
    }

    @Test @DisplayName("AUD-01 / AUD-02 auditoría con eventos esperados y sin correo ni tokens; DB-01 y AUD-04 sin permisos de esquema ni de modificación")
    void audit() throws Exception {
        activeAccount(EMAIL);
        login(EMAIL, PASSWORD);
        List<Map<String, Object>> rows = admin.queryForList("SELECT action, context, resource_type, outcome, person_id FROM audit_event");
        assertThat(rows).extracting(m -> m.get("action")).contains("ACCOUNT_REGISTERED", "EMAIL_VERIFIED", "TEACHER_PROFILE_ACTIVATED", "LOGIN");
        assertThat(rows).allSatisfy(m -> assertThat(m.get("person_id")).isNotNull());
        String all = admin.queryForList("SELECT audit_event::text FROM audit_event", String.class).toString();
        assertThat(all).doesNotContain("example.test").doesNotContain(PASSWORD);
        assertThatThrownBy(() -> appJdbc.execute("CREATE TABLE intruso (id int)")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> appJdbc.update("UPDATE audit_event SET action = 'X'")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> appJdbc.update("DELETE FROM audit_event")).isInstanceOf(DataAccessException.class);
    }

    @Test @DisplayName("DB-04 / DB-06 unicidad de correo y token sin valor en claro")
    void db() throws Exception {
        activeAccount(EMAIL);
        assertThatThrownBy(() -> admin.update(
                "INSERT INTO person (id, email_normalized, display_name, status, created_at, updated_at) VALUES (gen_random_uuid(), ?, 'x', 'PENDING', now(), now())", EMAIL))
                .isInstanceOf(DataAccessException.class);
        assertThat(admin.queryForObject("SELECT min(octet_length(token_hash)) FROM one_time_token", Integer.class)).isEqualTo(32);
    }
}
