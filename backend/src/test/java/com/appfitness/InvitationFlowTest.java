package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** INV-01 a INV-17. Datos ficticios, PostgreSQL real, correo capturado. */
class InvitationFlowTest extends IntegrationTest {
    static final String INVITED = "invitada@example.test";

    private MvcResult lookup(String token) throws Exception {
        return post("/api/v1/invitations/lookups", "{\"token\":\"" + token + "\"}");
    }

    private String visibleStatus(Persona teacher, String id) throws Exception {
        MvcResult list = getAs(teacher, "/api/v1/teacher/invitations");
        java.util.List<String> found = com.jayway.jsonpath.JsonPath.read(list.getResponse().getContentAsString(), "$[?(@.id=='" + id + "')].status");
        return found.isEmpty() ? null : found.get(0);
    }

    @Test @DisplayName("INV-01 / INV-05 crear invitación: Pendiente, un correo, solo la huella del enlace y contenido mínimo escapado")
    void createInvitation() throws Exception {
        Persona prof = teacher("prof@example.test", "<script>alert(1)</script> Profe");
        MvcResult r = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"  Invitada@Example.TEST \"}");
        assertThat(r.getResponse().getStatus()).isEqualTo(201);
        assertThat(json(r, "$.status")).isEqualTo("PENDING");
        assertThat(json(r, "$.email")).isEqualTo(INVITED);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        var m = mail.sent.get(0);
        assertThat(m.to()).isEqualTo(INVITED);
        assertThat(m.html()).doesNotContain("<script>").contains("&lt;script&gt;");
        assertThat(m.text()).contains("/accept-invitation#token=");
        String token = TestSupport.CapturingMail.tokenOf(m);
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation WHERE encode(token_hash,'escape') LIKE ?", Integer.class, "%" + token + "%")).isZero();
        assertThat(admin.queryForObject("SELECT octet_length(token_hash) FROM invitation", Integer.class)).isEqualTo(32);
        assertThat(admin.queryForObject("SELECT expires_at - created_at FROM invitation", String.class)).startsWith("14 days");
    }

    @Test @DisplayName("INV-02 / CA-10 la respuesta al profesor y el correo son iguales con y sin cuenta del invitado")
    void teacherCannotInferAccount() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        teacher("conocida@example.test", "Conocida");
        MvcResult withAccount = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"conocida@example.test\"}");
        MvcResult noAccount = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"desconocida@example.test\"}");
        assertThat(withAccount.getResponse().getStatus()).isEqualTo(noAccount.getResponse().getStatus()).isEqualTo(201);
        assertThat(withAccount.getResponse().getContentAsString().replaceAll("[0-9a-f-]{36}|\\d{4}-[0-9T:.Z-]+|conocida|desconocida", "X"))
                .isEqualTo(noAccount.getResponse().getContentAsString().replaceAll("[0-9a-f-]{36}|\\d{4}-[0-9T:.Z-]+|conocida|desconocida", "X"));
        awaitMailIdle();
        assertThat(mail.sent).hasSize(2);
        assertThat(mail.sent.get(0).text().replaceAll("token=[\\w-]+", "").replaceAll("\\S+@\\S+", ""))
                .isEqualTo(mail.sent.get(1).text().replaceAll("token=[\\w-]+", "").replaceAll("\\S+@\\S+", ""));
        // Estados que ve el profesor: sin Rechazada ni ninguna pista de cuenta.
        String list = getAs(prof, "/api/v1/teacher/invitations").getResponse().getContentAsString();
        assertThat(list).doesNotContain("REJECT").doesNotContain("DECLINED").doesNotContain("account");
    }

    @Test @DisplayName("INV-07 invitar al propio correo se rechaza")
    void selfInvite() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        MvcResult r = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\" PROF@example.test\"}");
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(r.getResponse().getContentAsString()).contains("cannot_invite_self");
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation", Integer.class)).isZero();
        assertThat(postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"no-es-correo\"}").getResponse().getStatus()).isEqualTo(400);
    }

    @Test @DisplayName("INV-03 / INV-04 / INV-06 / INV-08 estados visibles: Pendiente, Aceptada, Vencida y Cancelada; un rechazo sigue Pendiente")
    void visibleStates() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        String pending = invite(prof, "a@example.test");
        String toCancel = invite(prof, "b@example.test");
        String toDecline = invite(prof, "c@example.test");
        String toExpire = invite(prof, "d@example.test");
        Linked accepted = newStudent(prof, "e@example.test", "Alumna E");

        assertThat(postAs(prof, "/api/v1/teacher/invitations/" + toCancel + "/cancellation", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(post("/api/v1/invitations/declinations", "{\"token\":\"" + invitationToken("c@example.test") + "\"}").getResponse().getStatus()).isEqualTo(204);

        assertThat(visibleStatus(prof, pending)).isEqualTo("PENDING");
        assertThat(visibleStatus(prof, toCancel)).isEqualTo("CANCELLED");
        assertThat(visibleStatus(prof, toDecline)).as("el rechazo no se revela").isEqualTo("PENDING");
        assertThat(visibleStatus(prof, accepted.invitationId())).isEqualTo("ACCEPTED");

        clock.advance(Duration.ofDays(15));
        assertThat(visibleStatus(prof, pending)).isEqualTo("EXPIRED");
        assertThat(visibleStatus(prof, toDecline)).as("el rechazo vence como cualquier pendiente").isEqualTo("EXPIRED");
        assertThat(visibleStatus(prof, toExpire)).isEqualTo("EXPIRED");
        assertThat(visibleStatus(prof, toCancel)).isEqualTo("CANCELLED");
        assertThat(visibleStatus(prof, accepted.invitationId())).isEqualTo("ACCEPTED");

        // Cancelar una cancelada es idempotente. Una aceptada no se cancela.
        assertThat(postAs(prof, "/api/v1/teacher/invitations/" + toCancel + "/cancellation", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(postAs(prof, "/api/v1/teacher/invitations/" + accepted.invitationId() + "/cancellation", "{}").getResponse().getStatus()).isEqualTo(409);
    }

    @Test @DisplayName("INV-09 el invitado ve lo mismo exista o no su cuenta; vencida, cancelada, aceptada y desconocida dan la misma respuesta")
    void publicViewIsUniform() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        teacher("conocida@example.test", "Conocida");
        invite(prof, "conocida@example.test");
        invite(prof, "desconocida@example.test");
        MvcResult known = lookup(invitationToken("conocida@example.test"));
        MvcResult unknown = lookup(invitationToken("desconocida@example.test"));
        assertThat(known.getResponse().getStatus()).isEqualTo(200).isEqualTo(unknown.getResponse().getStatus());
        assertThat(known.getResponse().getContentAsString().replaceAll("conocida|desconocida", "X").replaceAll("\\d{4}-[0-9T:.Z-]+", "T"))
                .isEqualTo(unknown.getResponse().getContentAsString().replaceAll("conocida|desconocida", "X").replaceAll("\\d{4}-[0-9T:.Z-]+", "T"));
        assertThat(known.getResponse().getContentAsString()).contains("Profe Uno").doesNotContain("Conocida");

        // Todos los casos no accionables producen exactamente la misma respuesta.
        Linked accepted = newStudent(prof, "ok@example.test", "Alumno Ok");
        String acceptedToken = TestSupport.CapturingMail.tokenOf(mail.sent.stream().filter(m -> m.to().equals("ok@example.test")).findFirst().orElseThrow());
        String cancelledId = invite(prof, "cancelada@example.test");
        String cancelledToken = invitationToken("cancelada@example.test");
        postAs(prof, "/api/v1/teacher/invitations/" + cancelledId + "/cancellation", "{}");
        invite(prof, "vence@example.test");
        String expiredToken = invitationToken("vence@example.test");
        clock.advance(Duration.ofDays(15));
        List<MvcResult> invalid = List.of(lookup(acceptedToken), lookup(cancelledToken), lookup(expiredToken), lookup("inventado-123"), lookup("x"));
        for (MvcResult r : invalid) {
            assertThat(r.getResponse().getStatus()).isEqualTo(400);
            assertThat(normalized(r)).isEqualTo(normalized(invalid.get(0)));
        }
        assertThat(normalized(invalid.get(0))).contains("invitation_invalid");
        assertThat(accepted.linkId()).isNotBlank();
    }

    @Test @DisplayName("INV-10 / INV-11 aceptar exige sesión de la cuenta verificada con el correo fijado; es una acción explícita")
    void acceptRequiresMatchingVerifiedAccount() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona other = teacher("otra@example.test", "Otra");
        Persona right = teacher(INVITED, "Invitada");
        invite(prof, INVITED);
        String token = invitationToken(INVITED);
        // Abrir la vista no acepta nada.
        lookup(token);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/invitations/acceptances").param("token", token));
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();

        assertThat(post("/api/v1/invitations/acceptances", "{\"token\":\"" + token + "\"}").getResponse().getStatus()).as("sin sesión").isEqualTo(401);
        MvcResult wrong = accept(other.cookie(), token);
        assertThat(wrong.getResponse().getStatus()).isEqualTo(400);
        assertThat(normalized(wrong)).isEqualTo(normalized(lookup("inventado-123")));
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isZero();

        MvcResult ok = accept(right.cookie(), token);
        assertThat(ok.getResponse().getStatus()).isEqualTo(200);
        assertThat(json(ok, "$.outcome")).isEqualTo("LINKED");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("INV-12 el alta desde el enlace crea una cuenta verificada con el correo fijado, inicia sesión y no acepta por sí sola")
    void registrationFromLink() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        invite(prof, "nueva@example.test");
        String token = invitationToken("nueva@example.test");
        MvcResult weak = post("/api/v1/invitations/registrations", "{\"token\":\"" + token + "\",\"displayName\":\"Nueva\",\"password\":\"corta\",\"acceptTerms\":true}");
        assertThat(weak.getResponse().getStatus()).isEqualTo(400);
        assertThat(admin.queryForObject("SELECT count(*) FROM person WHERE email_normalized = 'nueva@example.test'", Integer.class)).isZero();

        MvcResult reg = post("/api/v1/invitations/registrations", "{\"token\":\"" + token + "\",\"displayName\":\"Nueva\",\"password\":\"" + PASSWORD + "\",\"acceptTerms\":true}");
        assertThat(reg.getResponse().getStatus()).isEqualTo(201);
        Cookie session = reg.getResponse().getCookie("SESSION");
        assertThat(session).as("inicio de sesión automático").isNotNull();
        assertThat(admin.queryForObject("SELECT status FROM person WHERE email_normalized = 'nueva@example.test'", String.class)).isEqualTo("ACTIVE");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'nueva@example.test')", Integer.class)).isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).as("el perfil de alumno nace al aceptar").isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM terms_acceptance WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'nueva@example.test')", Integer.class)).isEqualTo(1);
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/me").cookie(session)).andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(login("nueva@example.test", PASSWORD).getResponse().getStatus()).isEqualTo(200);
        // El enlace no sirve para crear otra cuenta.
        assertThat(post("/api/v1/invitations/registrations", "{\"token\":\"" + token + "\",\"displayName\":\"Otra\",\"password\":\"otra-clave-larga-123\",\"acceptTerms\":true}").getResponse().getStatus()).isEqualTo(409);
        assertThat(accept(session, token).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("INV-13 aceptar dos veces es idempotente: una sola vinculación")
    void acceptTwice() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, INVITED, "Invitada");
        String token = invitationToken(INVITED);
        MvcResult again = accept(l.student().cookie(), token);
        assertThat(again.getResponse().getStatus()).isEqualTo(200);
        assertThat(json(again, "$.outcome")).isEqualTo("ALREADY_ACCEPTED");
        assertThat(json(again, "$.linkId")).isEqualTo(l.linkId());
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'INVITATION_ACCEPTED'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("INV-14 aceptaciones simultáneas: una sola vinculación y un solo perfil de alumno")
    void concurrentAcceptance() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona student = teacher(INVITED, "Invitada");
        invite(prof, INVITED);
        String token = invitationToken(INVITED);
        List<Callable<MvcResult>> jobs = new ArrayList<>();
        for (int i = 0; i < 6; i++) jobs.add(() -> accept(student.cookie(), token));
        List<MvcResult> results = parallel(jobs);
        List<String> outcomes = new ArrayList<>();
        for (MvcResult r : results) {
            assertThat(r.getResponse().getStatus()).isEqualTo(200);
            outcomes.add(json(r, "$.outcome"));
        }
        assertThat(outcomes.stream().filter("LINKED"::equals).count()).isEqualTo(1);
        assertThat(outcomes.stream().filter("ALREADY_ACCEPTED"::equals).count()).isEqualTo(5);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action IN ('INVITATION_ACCEPTED','LINK_CREATED')", Integer.class)).isEqualTo(2);
    }

    @Test @DisplayName("INV-06 / INV-15 invitación vencida, cancelada, con enlace alterado o inventado no se puede aceptar")
    void invalidAcceptance() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona student = teacher(INVITED, "Invitada");
        String id = invite(prof, INVITED);
        String token = invitationToken(INVITED);
        assertThat(accept(student.cookie(), token + "x").getResponse().getStatus()).isEqualTo(400);
        assertThat(accept(student.cookie(), "inventado").getResponse().getStatus()).isEqualTo(400);
        postAs(prof, "/api/v1/teacher/invitations/" + id + "/cancellation", "{}");
        assertThat(accept(student.cookie(), token).getResponse().getStatus()).as("cancelada").isEqualTo(400);

        clock.advance(Duration.ofMinutes(6)); // pasa el intervalo mínimo de reenvío
        String second = invite(prof, INVITED);
        String token2 = invitationToken(INVITED);
        clock.advance(Duration.ofDays(15));
        assertThat(accept(student.cookie(), token2).getResponse().getStatus()).as("vencida").isEqualTo(400);
        assertThat(visibleStatus(prof, second)).isEqualTo("EXPIRED");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isZero();
    }

    @Test @DisplayName("rechazar: idempotente, invisible para el profesor, y el invitado aún puede aceptar mientras no venza")
    void declineIsInvisible() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona student = teacher(INVITED, "Invitada");
        String id = invite(prof, INVITED);
        String token = invitationToken(INVITED);
        assertThat(post("/api/v1/invitations/declinations", "{\"token\":\"" + token + "\"}").getResponse().getStatus()).isEqualTo(204);
        assertThat(post("/api/v1/invitations/declinations", "{\"token\":\"" + token + "\"}").getResponse().getStatus()).isEqualTo(204);
        assertThat(post("/api/v1/invitations/declinations", "{\"token\":\"inventado\"}").getResponse().getStatus()).isEqualTo(400);
        assertThat(visibleStatus(prof, id)).isEqualTo("PENDING");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();
        assertThat(accept(student.cookie(), token).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("INV-16 invitar a quien ya está vinculado informa solo al profesor; otro profesor no recibe ninguna pista")
    void alreadyLinked() throws Exception {
        Persona a = teacher("a@example.test", "Profe A");
        Persona b = teacher("b@example.test", "Profe B");
        Linked l = newStudent(a, INVITED, "Invitada");
        int invitations = admin.queryForObject("SELECT count(*) FROM invitation", Integer.class);
        mail.clear();
        MvcResult again = postAs(a, "/api/v1/teacher/invitations", "{\"email\":\"" + INVITED + "\"}");
        assertThat(again.getResponse().getStatus()).isEqualTo(409);
        assertThat(again.getResponse().getContentAsString()).contains("already_linked");
        awaitMailIdle();
        assertThat(mail.sent).isEmpty();
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation", Integer.class)).isEqualTo(invitations);
        // El profesor B invita al mismo correo: respuesta normal, sin saber nada del vínculo con A.
        MvcResult other = postAs(b, "/api/v1/teacher/invitations", "{\"email\":\"" + INVITED + "\"}");
        assertThat(other.getResponse().getStatus()).isEqualTo(201);
        assertThat(other.getResponse().getContentAsString()).doesNotContain("linked").doesNotContain(l.linkId());
    }

    @Test @DisplayName("VIN-06 tras finalizar, una invitación nueva crea una vinculación nueva")
    void reinviteAfterEnd() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked first = newStudent(prof, INVITED, "Invitada");
        assertThat(postAs(prof, "/api/v1/teacher/students/" + first.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        invite(prof, INVITED);
        MvcResult acc = accept(first.student().cookie(), invitationToken(INVITED));
        assertThat(json(acc, "$.outcome")).isEqualTo("LINKED");
        assertThat(json(acc, "$.linkId")).isNotEqualTo(first.linkId());
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isEqualTo(2);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("reenviar: el enlace anterior deja de servir, dentro del intervalo no se reenvía y la invitación sigue siendo una")
    void resend() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona student = teacher(INVITED, "Invitada");
        String id = invite(prof, INVITED);
        String first = invitationToken(INVITED);
        MvcResult tooSoon = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"" + INVITED + "\"}");
        assertThat(tooSoon.getResponse().getStatus()).isEqualTo(429);
        assertThat(tooSoon.getResponse().getHeader("Retry-After")).isNotNull();
        clock.advance(Duration.ofMinutes(6));
        MvcResult again = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"" + INVITED + "\"}");
        assertThat(again.getResponse().getStatus()).isEqualTo(201);
        assertThat(json(again, "$.id")).isEqualTo(id);
        String second = invitationToken(INVITED);
        assertThat(second).isNotEqualTo(first);
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation", Integer.class)).isEqualTo(1);
        assertThat(accept(student.cookie(), first).getResponse().getStatus()).isEqualTo(400);
        assertThat(accept(student.cookie(), second).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("D-034 una invitación no sustituye ni verifica una cuenta pendiente; la cuenta acepta solo tras verificarse ella misma")
    void invitationNeverTouchesPendingAccount() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        register("pendiente@example.test");
        String verification = lastToken(1);
        String hash = admin.queryForObject("SELECT password_hash FROM credential WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'pendiente@example.test')", String.class);
        // Para el profesor la invitación es normal: no sabe que hay una cuenta pendiente.
        MvcResult inv = postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"pendiente@example.test\"}");
        assertThat(inv.getResponse().getStatus()).isEqualTo(201);
        String token = invitationToken("pendiente@example.test");
        // El enlace no crea ni sustituye la cuenta.
        MvcResult reg = post("/api/v1/invitations/registrations", "{\"token\":\"" + token + "\",\"displayName\":\"Suplantador\",\"password\":\"clave-del-suplantador-9\",\"acceptTerms\":true}");
        assertThat(reg.getResponse().getStatus()).isEqualTo(409);
        assertThat(reg.getResponse().getCookie("SESSION")).isNull();
        assertThat(admin.queryForObject("SELECT password_hash FROM credential WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'pendiente@example.test')", String.class)).isEqualTo(hash);
        assertThat(admin.queryForObject("SELECT status FROM person WHERE email_normalized = 'pendiente@example.test'", String.class)).as("sigue sin verificar").isEqualTo("PENDING");
        assertThat(admin.queryForObject("SELECT display_name FROM person WHERE email_normalized = 'pendiente@example.test'", String.class)).isEqualTo("Ana Ficticia");
        // No puede aceptar: no puede ni iniciar sesión.
        assertThat(login("pendiente@example.test", PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link", Integer.class)).isZero();
        // El titular se verifica con su propio enlace de verificación y entonces sí acepta.
        assertThat(post("/api/v1/auth/email-verifications", "{\"token\":\"" + verification + "\",\"password\":\"" + PASSWORD + "\"}").getResponse().getStatus()).isEqualTo(204);
        Cookie cookie = loginCookie("pendiente@example.test", PASSWORD);
        assertThat(accept(cookie, token).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("INV-14 invitaciones simultáneas al mismo correo: una sola invitación abierta")
    void concurrentInvitations() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 6; i++) jobs.add(() -> postAs(prof, "/api/v1/teacher/invitations", "{\"email\":\"" + INVITED + "\"}").getResponse().getStatus());
        List<Integer> r = parallel(jobs);
        assertThat(r.stream().filter(c -> c == 201).count()).isEqualTo(1);
        assertThat(r.stream().filter(c -> c == 429).count()).isEqualTo(5);
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation", Integer.class)).isEqualTo(1);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(findInvitationToken(INVITED)).isPresent();
    }
}
