package com.appfitness;

import static org.awaitility.Awaitility.await;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Base: PostgreSQL real con las migraciones reales (ADR-T03, ADR-T09), reloj controlable y correo capturado. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSupport.Config.class)
abstract class IntegrationTest {
    static final String PASSWORD = "correcta-herradura-pila";

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("AF_DB_URL", () -> TestSupport.env("AF_TEST_DB_URL"));
        r.add("AF_DB_APP_USER", () -> TestSupport.env("AF_DB_APP_USER"));
        r.add("AF_DB_APP_PASSWORD", () -> TestSupport.env("AF_DB_APP_PASSWORD"));
        r.add("AF_DB_MIGRATOR_USER", () -> TestSupport.env("AF_DB_MIGRATOR_USER"));
        r.add("AF_DB_MIGRATOR_PASSWORD", () -> TestSupport.env("AF_DB_MIGRATOR_PASSWORD"));
    }

    @Autowired MockMvc mvc;
    @Autowired TestSupport.MutableClock clock;
    @Autowired TestSupport.CapturingMail mail;
    @Autowired JdbcTemplate appJdbc;
    @Autowired TestSupport.TrackingExecutor executor;
    static final JdbcTemplate ADMIN = TestSupport.migratorJdbc();
    final JdbcTemplate admin = ADMIN;

    @BeforeEach
    void clean() {
        awaitMailIdle(); // deja terminar los envíos asíncronos de la prueba anterior
        admin.execute("TRUNCATE person, audit_event, login_throttle, spring_session CASCADE");
        mail.clear();
        clock.reset();
    }

    /** CSRF con cookie y cabecera iguales, como lo hace el frontend (ADR-T06). */
    MockHttpServletRequestBuilder csrf(MockHttpServletRequestBuilder b) {
        return b.cookie(new Cookie("XSRF-TOKEN", "test-csrf")).header("X-XSRF-TOKEN", "test-csrf");
    }

    MvcResult post(String path, String json, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder b = csrf(MockMvcRequestBuilders.post(path)).contentType(MediaType.APPLICATION_JSON).content(json);
        if (cookies.length > 0) b.cookie(cookies);
        MvcResult r = mvc.perform(b).andReturn();
        // Registro y recuperación terminan en segundo plano (tiempo de respuesta uniforme): se espera a que acaben.
        awaitMailIdle();
        return r;
    }

    static String registrationJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"displayName\":\"Ana Ficticia\",\"password\":\"" + password + "\",\"acceptTerms\":true}";
    }

    static String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    MvcResult register(String email) throws Exception {
        return post("/api/v1/auth/registrations", registrationJson(email, PASSWORD));
    }

    /** Espera a que no queden envíos de correo en curso. Determinista: no depende de pausas. */
    void awaitMailIdle() {
        await().atMost(Duration.ofSeconds(10)).until(executor::idle);
    }

    /**
     * Devuelve el enésimo token de verificación en el orden en que se EMITIÓ (por fecha de creación en la base),
     * no en el orden de llegada del correo: los envíos asíncronos pueden llegar en cualquier orden.
     */
    String lastToken(int n) {
        await().atMost(Duration.ofSeconds(10)).until(() -> issuedTokens().size() >= n);
        return issuedTokens().get(n - 1);
    }

    private java.util.List<String> issuedTokens() {
        java.util.Map<String, Double> byToken = new java.util.LinkedHashMap<>();
        for (var m : java.util.List.copyOf(mail.sent)) {
            String token = TestSupport.CapturingMail.tokenOf(m);
            java.util.List<Double> at = admin.queryForList(
                    "SELECT extract(epoch FROM created_at)::float8 FROM one_time_token WHERE token_hash = sha256(convert_to(?, 'UTF8'))",
                    Double.class, token);
            if (!at.isEmpty()) byToken.put(token, at.get(0));
        }
        return byToken.entrySet().stream().sorted(java.util.Map.Entry.comparingByValue())
                .map(java.util.Map.Entry::getKey).toList();
    }

    /** Registra y verifica una cuenta ficticia. */
    void activeAccount(String email) throws Exception {
        register(email);
        String token = lastToken(1);
        post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}");
        mail.clear();
    }

    record Persona(String email, Cookie cookie) {}

    record Linked(Persona student, String linkId, String invitationId) {}

    static String named(String email, String name) {
        return "{\"email\":\"" + email + "\",\"displayName\":\"" + name + "\",\"password\":\"" + PASSWORD + "\",\"acceptTerms\":true}";
    }

    /** Cuenta de profesor verificada, con el nombre indicado. */
    void activeAccount(String email, String name) throws Exception {
        post("/api/v1/auth/registrations", named(email, name));
        String token = lastToken(1);
        post("/api/v1/auth/email-verifications", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}");
        mail.clear();
    }

    Cookie loginCookie(String email, String password) throws Exception {
        MvcResult r = login(email, password);
        if (r.getResponse().getStatus() != 200) throw new IllegalStateException("login " + r.getResponse().getStatus());
        return r.getResponse().getCookie("SESSION");
    }

    Persona teacher(String email, String name) throws Exception {
        activeAccount(email, name);
        return new Persona(email, loginCookie(email, PASSWORD));
    }

    MvcResult postAs(Persona p, String path, String json) throws Exception {
        return post(path, json, p.cookie());
    }

    MvcResult putAs(Persona p, String path, String json) throws Exception {
        return mvc.perform(csrf(MockMvcRequestBuilders.put(path)).contentType(MediaType.APPLICATION_JSON).content(json).cookie(p.cookie())).andReturn();
    }

    MvcResult getAs(Persona p, String path) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(path).cookie(p.cookie())).andReturn();
    }

    static String json(MvcResult r, String path) throws Exception {
        return String.valueOf((Object) com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), path));
    }

    static String normalized(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString().replaceAll("\"correlationId\":\"[^\"]*\"", "\"correlationId\":\"X\"");
    }

    /** Crea la invitación y devuelve su identificador. */
    String invite(Persona teacher, String email) throws Exception {
        MvcResult r = postAs(teacher, "/api/v1/teacher/invitations", "{\"email\":\"" + email + "\"}");
        if (r.getResponse().getStatus() != 201) throw new IllegalStateException("invite " + r.getResponse().getStatus() + r.getResponse().getContentAsString());
        return json(r, "$.id");
    }

    /**
     * Token de la invitación enviada a ese correo, buscado por la huella en la base (no por orden de llegada del correo).
     * Prefiere la invitación abierta; si no hay, la más reciente aceptada o cancelada.
     */
    java.util.Optional<String> findInvitationToken(String email) {
        String fallback = null;
        for (var m : java.util.List.copyOf(mail.sent)) {
            if (m.to().equals(email) && m.text().contains("/accept-invitation#")) {
                String t = TestSupport.CapturingMail.tokenOf(m);
                java.util.List<String> st = admin.queryForList("SELECT status FROM invitation WHERE token_hash = sha256(convert_to(?, 'UTF8'))", String.class, t);
                if (st.isEmpty()) continue;
                if (st.get(0).equals("PENDING") || st.get(0).equals("DECLINED")) return java.util.Optional.of(t);
                fallback = t;
            }
        }
        return java.util.Optional.ofNullable(fallback);
    }

    /** Token vigente de la invitación enviada a ese correo (por huella en la base, no por orden de llegada). */
    String invitationToken(String email) {
        await().atMost(Duration.ofSeconds(10)).until(() -> findInvitationToken(email).isPresent());
        return findInvitationToken(email).get();
    }

    MvcResult accept(Cookie cookie, String token) throws Exception {
        return post("/api/v1/invitations/acceptances", "{\"token\":\"" + token + "\"}", cookie);
    }

    /** Persona nueva: se registra desde el enlace (sesión automática) y acepta de forma explícita. */
    Linked newStudent(Persona teacher, String email, String name) throws Exception {
        String invitationId = invite(teacher, email);
        String token = invitationToken(email);
        MvcResult reg = post("/api/v1/invitations/registrations",
                "{\"token\":\"" + token + "\",\"displayName\":\"" + name + "\",\"password\":\"" + PASSWORD + "\",\"acceptTerms\":true}");
        if (reg.getResponse().getStatus() != 201) throw new IllegalStateException("alta " + reg.getResponse().getStatus());
        Cookie cookie = reg.getResponse().getCookie("SESSION");
        MvcResult acc = accept(cookie, token);
        if (acc.getResponse().getStatus() != 200) throw new IllegalStateException("aceptar " + acc.getResponse().getStatus());
        return new Linked(new Persona(email, cookie), json(acc, "$.linkId"), invitationId);
    }

    /** Persona con cuenta que acepta una invitación de otro profesor. */
    Linked linkExisting(Persona teacher, Persona student) throws Exception {
        String invitationId = invite(teacher, student.email());
        MvcResult acc = accept(student.cookie(), invitationToken(student.email()));
        if (acc.getResponse().getStatus() != 200) throw new IllegalStateException("aceptar " + acc.getResponse().getStatus());
        return new Linked(student, json(acc, "$.linkId"), invitationId);
    }

    <T> java.util.List<T> parallel(java.util.List<java.util.concurrent.Callable<T>> jobs) throws Exception {
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(jobs.size());
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.List<java.util.concurrent.Future<T>> futures = new java.util.ArrayList<>();
        for (java.util.concurrent.Callable<T> j : jobs) futures.add(pool.submit(() -> { start.await(); return j.call(); }));
        start.countDown();
        java.util.List<T> out = new java.util.ArrayList<>();
        for (java.util.concurrent.Future<T> f : futures) out.add(f.get(30, java.util.concurrent.TimeUnit.SECONDS));
        pool.shutdown();
        return out;
    }

    MvcResult login(String email, String password, Cookie... cookies) throws Exception {
        return post("/api/v1/auth/sessions", loginJson(email, password), cookies);
    }
}
