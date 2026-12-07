package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.MvcResult;

/** VIN-01 a VIN-08, auditoría de invitaciones y vinculaciones (AUD) y restricciones de la base (DB-03). */
class LinkLifecycleTest extends IntegrationTest {

    @Test @DisplayName("VIN-01 / VIN-02 / VIN-04 el profesor finaliza: efecto inmediato, aviso a la otra parte, historial e identidad conservados")
    void teacherEnds() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        assertThat(getAs(prof, "/api/v1/teacher/students/" + l.linkId()).getResponse().getStatus()).isEqualTo(200);
        mail.clear();

        assertThat(postAs(prof, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(getAs(prof, "/api/v1/teacher/students/" + l.linkId()).getResponse().getStatus()).as("el profesor pierde el acceso").isEqualTo(404);
        assertThat(getAs(prof, "/api/v1/teacher/students").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(l.student(), "/api/v1/student/teachers").getResponse().getContentAsString()).isEqualTo("[]");
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(mail.sent.get(0).to()).isEqualTo("alumno@example.test");
        assertThat(mail.sent.get(0).text()).contains("Profe Uno");

        // Sin borrados: identidad, perfiles y la vinculación como historial.
        assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).isEqualTo(2);
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT status FROM teacher_student_link", String.class)).isEqualTo("ENDED");
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link WHERE ended_by = (SELECT id FROM person WHERE email_normalized = 'prof@example.test') AND ended_at IS NOT NULL", Integer.class)).isEqualTo(1);
        // El alumno sigue pudiendo iniciar sesión.
        assertThat(login("alumno@example.test", PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("VIN-03 el alumno finaliza y el profesor pierde el acceso al instante")
    void studentEnds() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        mail.clear();
        assertThat(postAs(l.student(), "/api/v1/student/teachers/" + l.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(getAs(prof, "/api/v1/teacher/students/" + l.linkId()).getResponse().getStatus()).isEqualTo(404);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(mail.sent.get(0).to()).isEqualTo("prof@example.test");
        assertThat(admin.queryForObject("SELECT ended_by = student_id FROM teacher_student_link", Boolean.class)).isTrue();
    }

    @Test @DisplayName("VIN-07 finalizar dos veces o en paralelo es idempotente: un solo aviso y un solo evento")
    void endIsIdempotent() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        mail.clear();
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 3; i++) jobs.add(() -> postAs(prof, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}").getResponse().getStatus());
        for (int i = 0; i < 3; i++) jobs.add(() -> postAs(l.student(), "/api/v1/student/teachers/" + l.linkId() + "/termination", "{}").getResponse().getStatus());
        assertThat(parallel(jobs)).containsOnly(204);
        assertThat(postAs(prof, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        awaitMailIdle();
        assertThat(mail.sent).hasSize(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'LINK_ENDED'", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link WHERE status = 'ENDED'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("VIN-08 un tercero no puede finalizar ni consultar una vinculación ajena; responde igual que un recurso inexistente")
    void thirdPartyCannotEnd() throws Exception {
        Persona a = teacher("a@example.test", "Profe A");
        Persona b = teacher("b@example.test", "Profe B");
        Linked l = newStudent(a, "alumno@example.test", "Alumno Uno");
        Linked outsider = newStudent(b, "ajeno@example.test", "Alumno Ajeno");
        String missing = java.util.UUID.randomUUID().toString();

        MvcResult byOtherTeacher = postAs(b, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}");
        MvcResult nonexistent = postAs(b, "/api/v1/teacher/students/" + missing + "/termination", "{}");
        MvcResult byOtherStudent = postAs(outsider.student(), "/api/v1/student/teachers/" + l.linkId() + "/termination", "{}");
        assertThat(byOtherTeacher.getResponse().getStatus()).isEqualTo(404);
        assertThat(normalized(byOtherTeacher)).isEqualTo(normalized(nonexistent));
        assertThat(normalized(byOtherStudent)).isEqualTo(normalized(nonexistent));
        assertThat(admin.queryForObject("SELECT status FROM teacher_student_link WHERE id = ?::uuid", String.class, l.linkId())).isEqualTo("ACTIVE");
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'LINK_ENDED'", Integer.class)).isZero();
    }

    @Test @DisplayName("VIN-05 / CA-12 un alumno con dos profesores: finalizar con uno no afecta al otro, y los profesores no se ven entre sí")
    void studentWithTwoTeachers() throws Exception {
        Persona a = teacher("a@example.test", "Profe A");
        Persona b = teacher("b@example.test", "Profe B");
        Linked withA = newStudent(a, "alumna@example.test", "Alumna Compartida");
        Linked withB = linkExisting(b, withA.student());
        assertThat(withA.student().email()).isEqualTo(withB.student().email());
        assertThat(admin.queryForObject("SELECT count(*) FROM person WHERE email_normalized = 'alumna@example.test'", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isEqualTo(1);
        String teachers = getAs(withA.student(), "/api/v1/student/teachers").getResponse().getContentAsString();
        assertThat(teachers).contains("Profe A").contains("Profe B");

        assertThat(postAs(withA.student(), "/api/v1/student/teachers/" + withA.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(getAs(a, "/api/v1/teacher/students").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(b, "/api/v1/teacher/students").getResponse().getContentAsString()).contains("Alumna Compartida");
        assertThat(getAs(withA.student(), "/api/v1/student/teachers").getResponse().getContentAsString()).contains("Profe B").doesNotContain("Profe A");
    }

    @Test @DisplayName("AUD-01 / AUD-02 auditoría de invitaciones y vinculaciones: eventos esperados, con actor y contexto, sin correos ni tokens")
    void audit() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        String cancelled = invite(prof, "cancelada@example.test");
        postAs(prof, "/api/v1/teacher/invitations/" + cancelled + "/cancellation", "{}");
        invite(prof, "rechaza@example.test");
        post("/api/v1/invitations/declinations", "{\"token\":\"" + invitationToken("rechaza@example.test") + "\"}");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        postAs(l.student(), "/api/v1/me/teacher-profile", "{\"acceptTerms\":true}");
        postAs(prof, "/api/v1/teacher/students/" + l.linkId() + "/termination", "{}");
        clock.advance(java.time.Duration.ofMinutes(6));
        invite(prof, "rechaza@example.test"); // reenvío

        List<String> actions = admin.queryForList("SELECT action FROM audit_event ORDER BY id", String.class);
        assertThat(actions).contains("INVITATION_CREATED", "INVITATION_CANCELLED", "INVITATION_DECLINED", "INVITED_ACCOUNT_REGISTERED",
                "STUDENT_PROFILE_ACTIVATED", "INVITATION_ACCEPTED", "LINK_CREATED", "TEACHER_PROFILE_ACTIVATED", "LINK_ENDED", "INVITATION_RESENT");
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'LINK_ENDED' AND context = 'TEACHER' AND resource_type = 'teacher_student_link' AND outcome = 'SUCCESS' AND person_id IS NOT NULL AND occurred_at IS NOT NULL", Integer.class)).isEqualTo(1);
        // Sin correo, contraseña ni token en la auditoría de negocio.
        String all = admin.queryForList("SELECT audit_event::text FROM audit_event", String.class).toString();
        assertThat(all).doesNotContain("example.test").doesNotContain(PASSWORD);
        for (String email : List.of("cancelada@example.test", "rechaza@example.test", "alumno@example.test")) {
            findInvitationToken(email).ifPresent(t -> assertThat(all).doesNotContain(t));
        }
        // Solo añadir.
        assertThatThrownBy(() -> appJdbc.update("UPDATE audit_event SET action = 'X'")).isInstanceOf(DataAccessException.class);
    }

    @Test @DisplayName("DB-03 la base impide dos vinculaciones vigentes del mismo par, la auto-vinculación y dos invitaciones abiertas iguales")
    void databaseConstraints() throws Exception {
        Persona a = teacher("a@example.test", "Profe A");
        Linked l = newStudent(a, "alumno@example.test", "Alumno Uno");
        String t = admin.queryForObject("SELECT teacher_id::text FROM teacher_student_link", String.class);
        String s = admin.queryForObject("SELECT student_id::text FROM teacher_student_link", String.class);
        assertThatThrownBy(() -> admin.update("INSERT INTO teacher_student_link (id, teacher_id, student_id, status, started_at) VALUES (gen_random_uuid(), ?::uuid, ?::uuid, 'ACTIVE', now())", t, s))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> admin.update("INSERT INTO teacher_student_link (id, teacher_id, student_id, status, started_at) VALUES (gen_random_uuid(), ?::uuid, ?::uuid, 'ACTIVE', now())", t, t))
                .isInstanceOf(DataAccessException.class);
        invite(a, "x@example.test");
        assertThatThrownBy(() -> admin.update("INSERT INTO invitation (id, teacher_id, invited_email, status, token_hash, expires_at, created_at, updated_at, last_sent_at) "
                + "VALUES (gen_random_uuid(), ?::uuid, 'x@example.test', 'PENDING', sha256('otro'), now(), now(), now(), now())", t))
                .isInstanceOf(DataAccessException.class);
        // La cuenta de la aplicación no puede borrar vinculaciones ni invitaciones (historial).
        assertThatThrownBy(() -> appJdbc.update("DELETE FROM teacher_student_link")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> appJdbc.update("DELETE FROM invitation")).isInstanceOf(DataAccessException.class);
        assertThat(l.linkId()).isNotBlank();
    }
}
