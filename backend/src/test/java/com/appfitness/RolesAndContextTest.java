package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** ROL-01 a ROL-08: una identidad, varios perfiles, y un contexto que nunca concede permisos. */
class RolesAndContextTest extends IntegrationTest {

    @Test @DisplayName("ROL-01 / ROL-06 un alumno activa su perfil de profesor sin crear otra cuenta, con aceptación de condiciones; es idempotente")
    void studentActivatesTeacherProfile() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumna@example.test", "Alumna Sola");
        int people = admin.queryForObject("SELECT count(*) FROM person", Integer.class);
        assertThat(getAs(l.student(), "/api/v1/me").getResponse().getContentAsString()).contains("STUDENT").doesNotContain("TEACHER");

        assertThat(postAs(l.student(), "/api/v1/me/teacher-profile", "{\"acceptTerms\":false}").getResponse().getStatus()).isEqualTo(400);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_profile", Integer.class)).isEqualTo(1);

        MvcResult ok = postAs(l.student(), "/api/v1/me/teacher-profile", "{\"acceptTerms\":true}");
        assertThat(ok.getResponse().getStatus()).isEqualTo(200);
        assertThat(ok.getResponse().getContentAsString()).contains("TEACHER").contains("STUDENT");
        assertThat(admin.queryForObject("SELECT count(*) FROM person", Integer.class)).as("sin cuenta nueva").isEqualTo(people);
        int terms = admin.queryForObject("SELECT count(*) FROM terms_acceptance WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'alumna@example.test')", Integer.class);
        assertThat(terms).as("alta con enlace y activación").isEqualTo(2);

        assertThat(postAs(l.student(), "/api/v1/me/teacher-profile", "{\"acceptTerms\":true}").getResponse().getStatus()).isEqualTo(200);
        assertThat(admin.queryForObject("SELECT count(*) FROM terms_acceptance WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'alumna@example.test')", Integer.class)).isEqualTo(2);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'TEACHER_PROFILE_ACTIVATED'", Integer.class)).isEqualTo(2); // profesor original + activación
        // ya puede usar el contexto de profesor con la misma sesión
        assertThat(getAs(l.student(), "/api/v1/teacher/students").getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("ROL-02 el perfil de alumno solo nace al aceptar una invitación; no hay otra vía")
    void studentProfileOnlyByAcceptance() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isZero();
        MvcResult self = postAs(prof, "/api/v1/me/student-profile", "{\"acceptTerms\":true}");
        assertThat(self.getResponse().getStatus()).isIn(404, 405);
        assertThat(getAs(prof, "/api/v1/student/teachers").getResponse().getStatus()).isEqualTo(404);
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isZero();
        // invitar y no aceptar tampoco lo crea
        invite(prof, "futuro@example.test");
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isZero();
        newStudent(prof, "real@example.test", "Alumno Real");
        assertThat(admin.queryForObject("SELECT count(*) FROM student_profile", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("ROL-03 / ROL-05 / ISO-15 una persona con ambos roles usa los dos contextos con la misma sesión, sin mezclar datos")
    void dualPersonDoesNotMixContexts() throws Exception {
        Persona dual = teacher("dual@example.test", "Dual Persona");
        Persona other = teacher("otra@example.test", "Otra Profesora");
        Linked own = newStudent(dual, "su-alumno@example.test", "Su Alumno");           // dual es profesor de este alumno
        Linked asStudent = linkExisting(other, dual);                                       // dual es alumna de "otra"
        int sessionsBefore = admin.queryForObject("SELECT count(*) FROM spring_session", Integer.class);

        MvcResult asTeacher = getAs(dual, "/api/v1/teacher/students");
        MvcResult asStud = getAs(dual, "/api/v1/student/teachers");
        assertThat(asTeacher.getResponse().getStatus()).isEqualTo(200);
        assertThat(asStud.getResponse().getStatus()).isEqualTo(200);
        assertThat(asTeacher.getResponse().getContentAsString()).contains("Su Alumno").doesNotContain("Otra Profesora").doesNotContain("Dual Persona");
        assertThat(asStud.getResponse().getContentAsString()).contains("Otra Profesora").doesNotContain("Su Alumno");
        assertThat(admin.queryForObject("SELECT count(*) FROM spring_session", Integer.class)).as("sin reautenticar").isEqualTo(sessionsBefore);

        // Los identificadores de un contexto no sirven en el otro.
        assertThat(getAs(dual, "/api/v1/teacher/students/" + asStudent.linkId()).getResponse().getStatus()).isEqualTo(404);
        assertThat(postAs(dual, "/api/v1/teacher/students/" + asStudent.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(404);
        assertThat(postAs(dual, "/api/v1/student/teachers/" + own.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(404);
        assertThat(admin.queryForObject("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'", Integer.class)).isEqualTo(2);
        assertThat(getAs(dual, "/api/v1/me").getResponse().getContentAsString()).contains("STUDENT").contains("TEACHER");
    }

    @Test @DisplayName("ROL-04 un contexto sin perfil o falsificado se rechaza con la misma respuesta que un recurso inexistente")
    void contextWithoutProfileIsRejectedUniformly() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        int invitationsBefore = admin.queryForObject("SELECT count(*) FROM invitation", Integer.class);
        MvcResult nonexistent = getAs(prof, "/api/v1/student/no-existe");
        MvcResult teacherInStudent = getAs(prof, "/api/v1/student/teachers");
        MvcResult studentInTeacher = getAs(l.student(), "/api/v1/teacher/students");
        MvcResult studentWritesTeacher = postAs(l.student(), "/api/v1/teacher/invitations", "{\"email\":\"x@example.test\"}");
        for (MvcResult r : List.of(teacherInStudent, studentInTeacher, studentWritesTeacher)) {
            assertThat(r.getResponse().getStatus()).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(nonexistent));
        }
        assertThat(admin.queryForObject("SELECT count(*) FROM invitation", Integer.class)).isEqualTo(invitationsBefore);

        // El cliente no puede declarar su contexto por cabecera ni por parámetro.
        MvcResult spoof = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/teacher/students")
                .cookie(l.student().cookie()).header("X-Context", "teacher").header("X-Role", "TEACHER").param("context", "teacher")).andReturn();
        assertThat(spoof.getResponse().getStatus()).isEqualTo(404);
        // Sin sesión: 401, nunca 404 ni datos.
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/teacher/students")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/student/teachers")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test @DisplayName("el perfil se evalúa en cada solicitud: se activa a mitad de sesión y vale de inmediato")
    void profilesAreCheckedPerRequest() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Linked l = newStudent(prof, "alumno@example.test", "Alumno Uno");
        assertThat(getAs(l.student(), "/api/v1/teacher/students").getResponse().getStatus()).isEqualTo(404);
        postAs(l.student(), "/api/v1/me/teacher-profile", "{\"acceptTerms\":true}");
        assertThat(getAs(l.student(), "/api/v1/teacher/students").getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("identidad única: el alta desde invitación con un correo que ya tiene cuenta no crea otra ni cambia nada")
    void invitedRegistrationNeverDuplicatesIdentity() throws Exception {
        Persona prof = teacher("prof@example.test", "Profe Uno");
        Persona existing = teacher("existente@example.test", "Existente");
        String hash = admin.queryForObject("SELECT password_hash FROM credential WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'existente@example.test')", String.class);
        invite(prof, "existente@example.test");
        String token = invitationToken("existente@example.test");
        MvcResult r = post("/api/v1/invitations/registrations",
                "{\"token\":\"" + token + "\",\"displayName\":\"Suplantadora\",\"password\":\"clave-de-suplantacion-1\",\"acceptTerms\":true}");
        assertThat(r.getResponse().getStatus()).isEqualTo(409);
        assertThat(r.getResponse().getCookie("SESSION")).isNull();
        assertThat(admin.queryForObject("SELECT count(*) FROM person WHERE email_normalized = 'existente@example.test'", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT password_hash FROM credential WHERE person_id = (SELECT id FROM person WHERE email_normalized = 'existente@example.test')", String.class)).isEqualTo(hash);
        // La cuenta existente acepta con su propia sesión, sin duplicar identidad.
        assertThat(accept(existing.cookie(), token).getResponse().getStatus()).isEqualTo(200);
        assertThat(admin.queryForObject("SELECT count(*) FROM person WHERE email_normalized = 'existente@example.test'", Integer.class)).isEqualTo(1);
        assertThat(getAs(existing, "/api/v1/me").getResponse().getContentAsString()).contains("STUDENT").contains("TEACHER");
    }
}
