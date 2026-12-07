package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * ISO-01 a ISO-15. Dos profesores sin relación y alumnos con distintos vínculos. Se comprueba lo permitido y lo
 * denegado, y que ningún profesor puede consultar, modificar ni inferir información privada de los recursos del otro.
 *
 * Fixture:
 *   PROF-A (Profe Ana) ── ALU-1 (Alu Uno-A), ALU-2 (Alu Dos-AB), ALU-4 (Alu Cuatro-Ex, vínculo ya finalizado)
 *   PROF-B (Profe Beto) ── ALU-2 (Alu Dos-AB), ALU-3 (Alu Tres-B). B además tiene una invitación pendiente sin aceptar.
 */
class IsolationTest extends IntegrationTest {
    Persona profA, profB, alu1, alu2, alu3, alu4;
    Linked l1, l2a, l2b, l3, l4;
    String invitationA, invitationB;

    void fixture() throws Exception {
        profA = teacher("ana@example.test", "Profe Ana");
        profB = teacher("beto@example.test", "Profe Beto");
        l1 = newStudent(profA, "alu1@example.test", "Alu Uno-A");
        l2a = newStudent(profA, "alu2@example.test", "Alu Dos-AB");
        l2b = linkExisting(profB, l2a.student());
        l3 = newStudent(profB, "alu3@example.test", "Alu Tres-B");
        l4 = newStudent(profA, "alu4@example.test", "Alu Cuatro-Ex");
        postAs(profA, "/api/v1/teacher/students/" + l4.linkId() + "/termination", "{}");
        invitationA = invite(profA, "pendiente-a@example.test");
        invitationB = invite(profB, "pendiente-b@example.test");
        alu1 = l1.student(); alu2 = l2a.student(); alu3 = l3.student(); alu4 = l4.student();
        awaitMailIdle();
        mail.clear();
    }

    private String body(MvcResult r) throws Exception { return r.getResponse().getContentAsString(); }

    private int count(String sql, Object... args) { return admin.queryForObject(sql, Integer.class, args); }

    @Test @DisplayName("ISO-01 / ISO-04 cada profesor ve solo sus alumnos y sus invitaciones")
    void eachTeacherSeesOnlyOwn() throws Exception {
        fixture();
        String a = body(getAs(profA, "/api/v1/teacher/students"));
        String b = body(getAs(profB, "/api/v1/teacher/students"));
        assertThat(a).contains("Alu Uno-A").contains("Alu Dos-AB").doesNotContain("Alu Tres-B").doesNotContain("Alu Cuatro-Ex");
        assertThat(b).contains("Alu Dos-AB").contains("Alu Tres-B").doesNotContain("Alu Uno-A").doesNotContain("Alu Cuatro-Ex");
        String invA = body(getAs(profA, "/api/v1/teacher/invitations"));
        String invB = body(getAs(profB, "/api/v1/teacher/invitations"));
        assertThat(invA).contains("pendiente-a@example.test").doesNotContain("pendiente-b@example.test").doesNotContain(invitationB).doesNotContain("alu3@example.test");
        assertThat(invB).contains("pendiente-b@example.test").doesNotContain("pendiente-a@example.test").doesNotContain(invitationA).doesNotContain("alu1@example.test");
        // Nada de lo que recibe un profesor menciona al otro profesor ni sus identificadores.
        for (String all : List.of(a, invA)) {
            assertThat(all).doesNotContain("Profe Beto").doesNotContain("beto@example.test").doesNotContain(l2b.linkId()).doesNotContain(l3.linkId());
        }
        for (String all : List.of(b, invB)) {
            assertThat(all).doesNotContain("Profe Ana").doesNotContain("ana@example.test").doesNotContain(l1.linkId()).doesNotContain(l2a.linkId());
        }
        // Ningún listado expone correos de alumnos ni identificadores de persona.
        assertThat(a).doesNotContain("alu1@example.test").doesNotContain("alu2@example.test").doesNotContain("personId").doesNotContain("studentId");
    }

    @Test @DisplayName("ISO-02 / ISO-08 / ISO-10 un profesor no puede consultar vinculaciones ajenas: la respuesta es idéntica a la de un recurso inexistente")
    void foreignResourcesLookNonexistent() throws Exception {
        fixture();
        MvcResult nonexistent = getAs(profA, "/api/v1/teacher/students/" + UUID.randomUUID());
        assertThat(nonexistent.getResponse().getStatus()).isEqualTo(404);
        for (String foreign : List.of(l3.linkId(), l2b.linkId())) { // vínculos de B, uno de ellos con un alumno que también es de A
            MvcResult r = getAs(profA, "/api/v1/teacher/students/" + foreign);
            assertThat(r.getResponse().getStatus()).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(nonexistent));
        }
        // Un vínculo propio ya finalizado también se comporta como inexistente.
        assertThat(normalized(getAs(profA, "/api/v1/teacher/students/" + l4.linkId()))).isEqualTo(normalized(nonexistent));
        // Lo propio sí se ve.
        MvcResult own = getAs(profA, "/api/v1/teacher/students/" + l1.linkId());
        assertThat(own.getResponse().getStatus()).isEqualTo(200);
        assertThat(body(own)).contains("Alu Uno-A");
        // Los identificadores no son predecibles ni secuenciales.
        assertThat(l1.linkId()).isNotEqualTo(l2a.linkId()).matches("[0-9a-f-]{36}");
        // Las vinculaciones de B con ALU-2 y de A con ALU-2 son recursos distintos.
        assertThat(l2a.linkId()).isNotEqualTo(l2b.linkId());
        assertThat(getAs(profB, "/api/v1/teacher/students/" + l2a.linkId()).getResponse().getStatus()).isEqualTo(404);
        assertThat(getAs(profB, "/api/v1/teacher/students/" + l2b.linkId()).getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("ISO-09 / ISO-13 un profesor no puede modificar recursos ajenos: finalizar o cancelar da 404 y no cambia nada ni se audita")
    void cannotModifyForeignResources() throws Exception {
        fixture();
        int auditBefore = count("SELECT count(*) FROM audit_event");
        MvcResult nonexistent = postAs(profA, "/api/v1/teacher/students/" + UUID.randomUUID() + "/termination", "{}");
        MvcResult endForeign = postAs(profA, "/api/v1/teacher/students/" + l3.linkId() + "/termination", "{}");
        MvcResult endForeignShared = postAs(profA, "/api/v1/teacher/students/" + l2b.linkId() + "/termination", "{}");
        MvcResult cancelForeign = postAs(profA, "/api/v1/teacher/invitations/" + invitationB + "/cancellation", "{}");
        MvcResult cancelNonexistent = postAs(profA, "/api/v1/teacher/invitations/" + UUID.randomUUID() + "/cancellation", "{}");
        for (MvcResult r : List.of(endForeign, endForeignShared, cancelForeign, cancelNonexistent, nonexistent)) {
            assertThat(r.getResponse().getStatus()).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(nonexistent));
        }
        assertThat(count("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'")).isEqualTo(4); // l1, l2a, l2b, l3
        assertThat(admin.queryForObject("SELECT status FROM invitation WHERE id = ?::uuid", String.class, invitationB)).isEqualTo("PENDING");
        assertThat(count("SELECT count(*) FROM audit_event")).as("las denegaciones no producen efectos").isEqualTo(auditBefore);
        awaitMailIdle();
        assertThat(mail.sent).as("ni avisos").isEmpty();

        // Campos de propiedad enviados por el cliente se ignoran: la invitación es del profesor autenticado.
        MvcResult forged = postAs(profA, "/api/v1/teacher/invitations",
                "{\"email\":\"forjada@example.test\",\"teacherId\":\"" + admin.queryForObject("SELECT id FROM person WHERE email_normalized = 'beto@example.test'", String.class)
                        + "\",\"teacher_id\":\"x\",\"status\":\"ACCEPTED\"}");
        assertThat(forged.getResponse().getStatus()).isEqualTo(201);
        assertThat(admin.queryForObject("SELECT teacher_id = (SELECT id FROM person WHERE email_normalized = 'ana@example.test') AND status = 'PENDING' FROM invitation WHERE invited_email = 'forjada@example.test'", Boolean.class)).isTrue();
        // Parámetros de consulta no cambian de quién son los datos.
        String list = body(mvc.perform(MockMvcRequestBuilders.get("/api/v1/teacher/invitations").param("teacherId",
                admin.queryForObject("SELECT id::text FROM person WHERE email_normalized = 'beto@example.test'", String.class)).cookie(profA.cookie())).andReturn());
        assertThat(list).doesNotContain("pendiente-b@example.test");
        assertThat(mvc.perform(MockMvcRequestBuilders.get("/api/v1/teacher/invitations").param("size", "100000").param("page", "-5").cookie(profA.cookie()))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test @DisplayName("ISO-05 / ISO-03 el alumno ve solo sus propios vínculos; un alumno con dos profesores los ve y ellos no se ven entre sí")
    void studentSeesOnlyOwn() throws Exception {
        fixture();
        String s1 = body(getAs(alu1, "/api/v1/student/teachers"));
        String s2 = body(getAs(alu2, "/api/v1/student/teachers"));
        String s3 = body(getAs(alu3, "/api/v1/student/teachers"));
        String s4 = body(getAs(alu4, "/api/v1/student/teachers"));
        assertThat(s1).contains("Profe Ana").doesNotContain("Profe Beto");
        assertThat(s2).contains("Profe Ana").contains("Profe Beto");
        assertThat(s3).contains("Profe Beto").doesNotContain("Profe Ana");
        assertThat(s4).isEqualTo("[]");
        assertThat(s1).doesNotContain(l2a.linkId()).doesNotContain(l2b.linkId());
        // Un alumno no puede finalizar el vínculo de otro alumno, aunque comparta profesor.
        MvcResult nonexistent = postAs(alu1, "/api/v1/student/teachers/" + UUID.randomUUID() + "/termination", "{}");
        for (String foreign : List.of(l2a.linkId(), l2b.linkId(), l3.linkId())) {
            MvcResult r = postAs(alu1, "/api/v1/student/teachers/" + foreign + "/termination", "{}");
            assertThat(r.getResponse().getStatus()).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(nonexistent));
        }
        // Un alumno no entra al contexto de profesor, ni siquiera para leer sus propios datos.
        assertThat(getAs(alu1, "/api/v1/teacher/students").getResponse().getStatus()).isEqualTo(404);
        assertThat(postAs(alu1, "/api/v1/teacher/invitations", "{\"email\":\"no@example.test\"}").getResponse().getStatus()).isEqualTo(404);
        assertThat(getAs(alu1, "/api/v1/me").getResponse().getContentAsString()).doesNotContain("Alu Dos-AB").doesNotContain("Profe");
        assertThat(count("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'")).isEqualTo(4);
    }

    @Test @DisplayName("ISO-06 / ISO-07 inferencia: invitar a correos vinculados o invitados por el otro profesor se comporta igual que a correos nuevos")
    void teacherCannotInferOthersData() throws Exception {
        fixture();
        // A invita: un correo nuevo, un alumno de B, el invitado pendiente de B y una cuenta de profesor.
        MvcResult fresh = postAs(profA, "/api/v1/teacher/invitations", "{\"email\":\"nuevo-total@example.test\"}");
        MvcResult bStudent = postAs(profA, "/api/v1/teacher/invitations", "{\"email\":\"alu3@example.test\"}");
        MvcResult bPending = postAs(profA, "/api/v1/teacher/invitations", "{\"email\":\"pendiente-b@example.test\"}");
        MvcResult bTeacher = postAs(profA, "/api/v1/teacher/invitations", "{\"email\":\"beto@example.test\"}");
        String shape = fresh.getResponse().getContentAsString().replaceAll("[0-9a-f-]{36}|\\d{4}-[0-9T:.Z-]+|[a-z0-9.-]+@example.test", "X");
        for (MvcResult r : List.of(bStudent, bPending, bTeacher)) {
            assertThat(r.getResponse().getStatus()).isEqualTo(201);
            assertThat(r.getResponse().getContentAsString().replaceAll("[0-9a-f-]{36}|\\d{4}-[0-9T:.Z-]+|[a-z0-9.-]+@example.test", "X")).isEqualTo(shape);
        }
        // Las invitaciones de A son suyas y distintas de las de B.
        assertThat(count("SELECT count(*) FROM invitation WHERE invited_email = 'pendiente-b@example.test'")).isEqualTo(2);
        assertThat(json(bPending, "$.id")).isNotEqualTo(invitationB);
        // El enlace de A no sirve para la invitación de B ni al revés: los tokens son por invitación.
        // Un alumno vinculado a B (ALU-3) acepta la invitación de A y queda vinculado a ambos sin tocar el vínculo con B.
        MvcResult accept = accept(alu3.cookie(), invitationToken("alu3@example.test"));
        assertThat(accept.getResponse().getStatus()).isEqualTo(200);
        assertThat(body(getAs(profB, "/api/v1/teacher/students"))).contains("Alu Tres-B").doesNotContain("Profe Ana");
        assertThat(body(getAs(profA, "/api/v1/teacher/students"))).contains("Alu Tres-B");
        assertThat(count("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE' AND student_id = (SELECT id FROM person WHERE email_normalized = 'alu3@example.test')")).isEqualTo(2);
    }

    @Test @DisplayName("ISO-11 / ISO-12 sin sesión nada se lee ni se modifica; finalizar un vínculo corta el acceso solo a esa relación")
    void unauthenticatedAndEndedAccess() throws Exception {
        fixture();
        List<MvcResult> anonymous = new ArrayList<>();
        anonymous.add(mvc.perform(MockMvcRequestBuilders.get("/api/v1/teacher/students")).andReturn());
        anonymous.add(mvc.perform(MockMvcRequestBuilders.get("/api/v1/teacher/students/" + l1.linkId())).andReturn());
        anonymous.add(mvc.perform(MockMvcRequestBuilders.get("/api/v1/teacher/invitations")).andReturn());
        anonymous.add(mvc.perform(MockMvcRequestBuilders.get("/api/v1/student/teachers")).andReturn());
        anonymous.add(post("/api/v1/teacher/invitations", "{\"email\":\"x@example.test\"}"));
        anonymous.add(post("/api/v1/teacher/students/" + l1.linkId() + "/termination", "{}"));
        anonymous.add(post("/api/v1/teacher/invitations/" + invitationA + "/cancellation", "{}"));
        anonymous.add(post("/api/v1/invitations/acceptances", "{\"token\":\"x\"}"));
        anonymous.add(post("/api/v1/me/teacher-profile", "{\"acceptTerms\":true}"));
        for (MvcResult r : anonymous) assertThat(r.getResponse().getStatus()).isEqualTo(401);
        // Operaciones con sesión pero sin token anti-CSRF se rechazan.
        assertThat(mvc.perform(MockMvcRequestBuilders.post("/api/v1/teacher/students/" + l1.linkId() + "/termination")
                .contentType("application/json").content("{}").cookie(profA.cookie())).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(count("SELECT count(*) FROM teacher_student_link WHERE status = 'ACTIVE'")).isEqualTo(4);

        // ALU-2 termina con A: A pierde el acceso, B conserva el suyo y ALU-2 solo ve a B.
        assertThat(postAs(alu2, "/api/v1/student/teachers/" + l2a.linkId() + "/termination", "{}").getResponse().getStatus()).isEqualTo(204);
        assertThat(getAs(profA, "/api/v1/teacher/students/" + l2a.linkId()).getResponse().getStatus()).isEqualTo(404);
        assertThat(body(getAs(profA, "/api/v1/teacher/students"))).doesNotContain("Alu Dos-AB");
        assertThat(body(getAs(profB, "/api/v1/teacher/students"))).contains("Alu Dos-AB");
        assertThat(body(getAs(alu2, "/api/v1/student/teachers"))).contains("Profe Beto").doesNotContain("Profe Ana");
        assertThat(getAs(profB, "/api/v1/teacher/students/" + l2b.linkId()).getResponse().getStatus()).isEqualTo(200);
    }
}
