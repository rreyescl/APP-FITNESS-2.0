package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Planificaciones (demo vertical): D-004, D-007, D-017, D-023, D-027 y D-029, con autorización y aislamiento.
 * El reloj de pruebas está en 2026-12-06. PostgreSQL real y datos ficticios.
 */
class PlanningTest extends IntegrationTest {
    static final String SQUAT = "00000000-0000-4000-8000-000000000001";
    static final String BENCH = "00000000-0000-4000-8000-000000000010";
    static final String PLANK = "00000000-0000-4000-8000-000000000022";

    static String exercise(String id, String prescription, String notes) {
        return "{\"exerciseId\":\"" + id + "\",\"prescription\":" + prescription + (notes == null ? "" : ",\"notes\":\"" + notes + "\"") + "}";
    }

    static String content(String name, String start, String end, String... sessions) {
        return "{\"name\":\"" + name + "\",\"description\":\"Plan ficticio de prueba\",\"startDate\":\"" + start + "\",\"endDate\":\"" + end
                + "\",\"blocks\":[{\"name\":\"Bloque 1\",\"weeks\":[{\"sessions\":[" + String.join(",", sessions) + "]}]}]}";
    }

    static String session(String label, String... exercises) {
        return "{\"label\":\"" + label + "\",\"exercises\":[" + String.join(",", exercises) + "]}";
    }

    static String demo(String name) {
        return content(name, "2026-12-01", "2026-12-31",
                session("Día 1 — Piernas", exercise(SQUAT, "{\"sets\":4,\"reps\":8,\"load_kg\":60}", "Bajar controlado")),
                session("Día 2 — Empuje", exercise(BENCH, "{\"sets\":3,\"reps\":10,\"load_kg\":40}", null)),
                session("Día 3 — Core", exercise(PLANK, "{\"sets\":3,\"duration_s\":45}", "Espalda neutra")));
    }

    record World(Persona teacher, Linked link) {}

    World world() throws Exception {
        Persona t = teacher("profe-plan@example.test", "Profe Planes");
        return new World(t, newStudent(t, "alumna-plan@example.test", "Alumna Planes"));
    }

    String create(World w, String body) throws Exception {
        MvcResult r = postAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/plans", body);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return json(r, "$.id");
    }

    MvcResult save(Persona t, String plan, int base, String body) throws Exception {
        return putAs(t, "/api/v1/teacher/plans/" + plan + "/draft", "{\"baseVersion\":" + base + ",\"content\":" + body + "}");
    }

    MvcResult publish(Persona t, String plan, int version, boolean ack) throws Exception {
        return postAs(t, "/api/v1/teacher/plans/" + plan + "/publication", "{\"version\":" + version + ",\"acknowledgeWarnings\":" + ack + "}");
    }

    @Test @DisplayName("recorrido: borrador invisible para el alumno, publicación explícita, nueva versión en borrador y versiones anteriores conservadas")
    void fullFlow() throws Exception {
        World w = world();
        String plan = create(w, demo("Fuerza diciembre"));
        MvcResult detail = getAs(w.teacher(), "/api/v1/teacher/plans/" + plan);
        assertThat(json(detail, "$.status")).isEqualTo("DRAFT");
        assertThat(json(detail, "$.latestVersion")).isEqualTo("1");
        assertThat(json(detail, "$.content.blocks[0].weeks[0].sessions.length()")).isEqualTo("3");
        assertThat(json(detail, "$.content.blocks[0].weeks[0].sessions[0].exercises[0].exerciseName")).isEqualTo("Sentadilla con barra");

        // El borrador no existe para el alumno: ni en la lista ni por identificador.
        assertThat(getAs(w.link().student(), "/api/v1/student/plans").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(w.link().student(), "/api/v1/student/plans/" + plan).getResponse().getStatus()).isEqualTo(404);

        // Editar el borrador crea la versión 2 (cada modificación es una versión completa).
        assertThat(save(w.teacher(), plan, 1, demo("Fuerza diciembre v2")).getResponse().getStatus()).isEqualTo(200);
        assertThat(publish(w.teacher(), plan, 2, false).getResponse().getStatus()).isEqualTo(200);
        MvcResult list = getAs(w.link().student(), "/api/v1/student/plans");
        assertThat(json(list, "$[0].name")).isEqualTo("Fuerza diciembre v2");
        assertThat(json(list, "$[0].teacherDisplayName")).isEqualTo("Profe Planes");
        MvcResult view = getAs(w.link().student(), "/api/v1/student/plans/" + plan);
        assertThat(view.getResponse().getStatus()).isEqualTo(200);
        assertThat(json(view, "$.version")).isEqualTo("2");
        assertThat(json(view, "$.content.blocks[0].weeks[0].sessions[2].exercises[0].prescription.duration_s")).isEqualTo("45");
        assertThat(json(view, "$.content.blocks[0].weeks[0].sessions[0].exercises[0].notes")).isEqualTo("Bajar controlado");

        // Modificar lo publicado crea la versión 3 en borrador: el alumno sigue viendo la 2.
        String changed = content("Fuerza diciembre v3", "2026-12-01", "2026-12-31",
                session("Día 1 — Piernas", exercise(SQUAT, "{\"sets\":3,\"reps\":8,\"load_kg\":70}", null)));
        assertThat(save(w.teacher(), plan, 2, changed).getResponse().getStatus()).isEqualTo(200);
        assertThat(json(getAs(w.teacher(), "/api/v1/teacher/plans/" + plan), "$.status")).isEqualTo("PUBLISHED_WITH_CHANGES");
        assertThat(json(getAs(w.link().student(), "/api/v1/student/plans/" + plan), "$.version")).isEqualTo("2");
        assertThat(publish(w.teacher(), plan, 3, false).getResponse().getStatus()).isEqualTo(200);
        assertThat(json(getAs(w.link().student(), "/api/v1/student/plans/" + plan), "$.content.blocks[0].weeks[0].sessions[0].exercises[0].prescription.load_kg")).isEqualTo("70");

        // Historial: las tres versiones se conservan y la 2 sigue intacta.
        MvcResult d = getAs(w.teacher(), "/api/v1/teacher/plans/" + plan);
        assertThat(json(d, "$.versions.length()")).isEqualTo("3");
        assertThat(JsonPath.<List<Object>>read(d.getResponse().getContentAsString(), "$.versions[?(@.publishedAt != null)].version")).containsExactlyInAnyOrder(2, 3);
        MvcResult v2 = getAs(w.teacher(), "/api/v1/teacher/plans/" + plan + "/versions/2");
        assertThat(json(v2, "$.content.name")).isEqualTo("Fuerza diciembre v2");
        assertThat(json(v2, "$.content.blocks[0].weeks[0].sessions.length()")).isEqualTo("3");
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan_version", Integer.class)).isEqualTo(3);

        // Auditoría de creación, guardado y publicación, sin datos del alumno.
        List<String> actions = admin.queryForList("SELECT action FROM audit_event WHERE resource_type = 'training_plan' ORDER BY id", String.class);
        assertThat(actions).containsExactly("PLAN_CREATED", "PLAN_VERSION_SAVED", "PLAN_PUBLISHED", "PLAN_VERSION_SAVED", "PLAN_PUBLISHED");
        assertThat(admin.queryForList("SELECT audit_event::text FROM audit_event WHERE resource_type = 'training_plan'", String.class).toString())
                .doesNotContain("example.test").doesNotContain("Alumna");
    }

    @Test @DisplayName("D-029: publicada con inicio futuro, el alumno no ve ni el título hasta la fecha de inicio")
    void futureStartIsHidden() throws Exception {
        World w = world();
        String plan = create(w, content("Plan de enero", "2026-12-20", "2027-01-19", session("Día 1", exercise(SQUAT, "{\"sets\":3,\"reps\":10}", null))));
        assertThat(publish(w.teacher(), plan, 1, false).getResponse().getStatus()).isEqualTo(200);
        assertThat(getAs(w.link().student(), "/api/v1/student/plans").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(w.link().student(), "/api/v1/student/plans/" + plan).getResponse().getStatus()).isEqualTo(404);
        clock.advance(Duration.ofDays(15)); // 2026-12-21
        assertThat(json(getAs(w.link().student(), "/api/v1/student/plans"), "$[0].name")).isEqualTo("Plan de enero");
    }

    @Test @DisplayName("aislamiento: otro profesor, otro alumno y el alumno en el contexto de profesor reciben 404 y no cambian nada")
    void isolation() throws Exception {
        World w = world();
        String plan = create(w, demo("Plan privado"));
        publish(w.teacher(), plan, 1, false);
        Persona other = teacher("otro-profe@example.test", "Otro Profe");
        Linked otherLink = newStudent(other, "otro-alumno@example.test", "Otro Alumno");
        Linked sameTeacherOtherStudent = newStudent(w.teacher(), "hermana@example.test", "Otra Alumna");

        MvcResult missing = getAs(other, "/api/v1/teacher/plans/" + java.util.UUID.randomUUID());
        for (MvcResult r : List.of(
                getAs(other, "/api/v1/teacher/plans/" + plan),
                getAs(other, "/api/v1/teacher/plans/" + plan + "/versions/1"),
                getAs(other, "/api/v1/teacher/students/" + w.link().linkId() + "/plans"),
                save(other, plan, 1, demo("Robado")),
                publish(other, plan, 1, false),
                postAs(other, "/api/v1/teacher/students/" + w.link().linkId() + "/plans", demo("Intruso")),
                getAs(otherLink.student(), "/api/v1/student/plans/" + plan),
                getAs(sameTeacherOtherStudent.student(), "/api/v1/student/plans/" + plan),
                getAs(w.link().student(), "/api/v1/teacher/plans/" + plan))) {
            assertThat(r.getResponse().getStatus()).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(missing));
        }
        assertThat(getAs(other, "/api/v1/teacher/plans").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(otherLink.student(), "/api/v1/student/plans").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(getAs(sameTeacherOtherStudent.student(), "/api/v1/student/plans").getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(json(getAs(other, "/api/v1/teacher/overview"), "$.publishedPlans")).isEqualTo("0");
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan_version", Integer.class)).isEqualTo(1);
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan", Integer.class)).isEqualTo(1);
        // Campos de propiedad enviados por el cliente se ignoran.
        String forged = demo("Con campos forjados").replaceFirst("\\{", "{\"teacherId\":\"x\",\"studentId\":\"y\",");
        assertThat(postAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/plans", forged).getResponse().getStatus()).isEqualTo(201);
    }

    @Test @DisplayName("al finalizar la vinculación, ni el profesor ni el alumno acceden a la planificación por esta vía")
    void endedLink() throws Exception {
        World w = world();
        String plan = create(w, demo("Plan con fin"));
        publish(w.teacher(), plan, 1, false);
        postAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/termination", "{}");
        assertThat(getAs(w.teacher(), "/api/v1/teacher/plans/" + plan).getResponse().getStatus()).isEqualTo(404);
        assertThat(getAs(w.link().student(), "/api/v1/student/plans/" + plan).getResponse().getStatus()).isEqualTo(404);
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan_version", Integer.class)).as("no se borra nada").isEqualTo(1);
    }

    @Test @DisplayName("validación: catálogo de ejercicios y parámetros, rangos, enteros y fechas")
    void validation() throws Exception {
        World w = world();
        String base = "/api/v1/teacher/students/" + w.link().linkId() + "/plans";
        record Case(String body, String code) {}
        for (Case c : List.of(
                new Case(content("X", "2026-12-01", "2026-12-31", session("D", exercise("00000000-0000-4000-8000-0000000000ff", "{}", null))), "exercise_unknown"),
                new Case(content("X", "2026-12-01", "2026-12-31", session("D", exercise(SQUAT, "{\"rpe\":8}", null))), "prescription_parameter_unknown"),
                new Case(content("X", "2026-12-01", "2026-12-31", session("D", exercise(SQUAT, "{\"sets\":0}", null))), "prescription_value_out_of_range"),
                new Case(content("X", "2026-12-01", "2026-12-31", session("D", exercise(SQUAT, "{\"reps\":8.5}", null))), "prescription_value_not_integer"),
                new Case(content("X", "2026-12-31", "2026-12-01", session("D")), "plan_dates_invalid"),
                new Case(content("", "2026-12-01", "2026-12-31", session("D")), "validation_error"))) {
            MvcResult r = postAs(w.teacher(), base, c.body());
            assertThat(r.getResponse().getStatus()).as(c.code()).isEqualTo(400);
            assertThat(r.getResponse().getContentAsString()).contains(c.code());
        }
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan", Integer.class)).isZero();
        // Carga decimal válida.
        assertThat(postAs(w.teacher(), base, content("Decimal", "2026-12-01", "2026-12-31", session("D", exercise(SQUAT, "{\"load_kg\":22.5}", null)))).getResponse().getStatus()).isEqualTo(201);
    }

    @Test @DisplayName("publicar: exige ejercicios, la última versión y confirmar la advertencia si la estructura excede la vigencia (D-027 B7)")
    void publishRules() throws Exception {
        World w = world();
        String empty = create(w, content("Vacío", "2026-12-01", "2026-12-31", session("Día 1")));
        assertThat(publish(w.teacher(), empty, 1, true).getResponse().getContentAsString()).contains("plan_empty");

        String longPlan = "{\"name\":\"Largo\",\"startDate\":\"2026-12-01\",\"endDate\":\"2026-12-07\",\"blocks\":[{\"weeks\":["
                + "{\"sessions\":[" + session("S1", exercise(SQUAT, "{\"sets\":3}", null)) + "]},"
                + "{\"sessions\":[" + session("S2", exercise(SQUAT, "{\"sets\":3}", null)) + "]}]}]}";
        String plan = create(w, longPlan);
        assertThat(json(getAs(w.teacher(), "/api/v1/teacher/plans/" + plan), "$.warnings[0]")).isEqualTo("structure_exceeds_validity");
        assertThat(publish(w.teacher(), plan, 1, false).getResponse().getContentAsString()).contains("plan_warnings_not_acknowledged");
        assertThat(publish(w.teacher(), plan, 2, true).getResponse().getContentAsString()).as("versión que no es la última").contains("plan_version_conflict");
        assertThat(publish(w.teacher(), plan, 1, true).getResponse().getStatus()).isEqualTo(200);
        assertThat(publish(w.teacher(), plan, 1, true).getResponse().getStatus()).as("idempotente").isEqualTo(200);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event WHERE action = 'PLAN_PUBLISHED'", Integer.class)).isEqualTo(1);
    }

    @Test @DisplayName("concurrencia: dos guardados sobre la misma versión base, solo uno gana; el otro recibe 409 y no se pierde ni duplica nada")
    void concurrentSaves() throws Exception {
        World w = world();
        String plan = create(w, demo("Concurrente"));
        assertThat(save(w.teacher(), plan, 0 + 5, demo("Base vieja")).getResponse().getContentAsString()).contains("plan_version_conflict");
        List<Callable<Integer>> jobs = new ArrayList<>();
        for (int i = 0; i < 5; i++) { int k = i; jobs.add(() -> save(w.teacher(), plan, 1, demo("Pestaña " + k)).getResponse().getStatus()); }
        List<Integer> r = parallel(jobs);
        assertThat(r.stream().filter(c -> c == 200).count()).isEqualTo(1);
        assertThat(r.stream().filter(c -> c == 409).count()).isEqualTo(4);
        assertThat(admin.queryForObject("SELECT latest_version FROM training_plan", Integer.class)).isEqualTo(2);
        assertThat(admin.queryForObject("SELECT count(*) FROM training_plan_version", Integer.class)).isEqualTo(2);
    }

    @Test @DisplayName("D-023: las versiones son inmutables en la base y conservan los datos del ejercicio aunque cambie el catálogo")
    void immutability() throws Exception {
        World w = world();
        String plan = create(w, demo("Inmutable"));
        assertThatThrownBy(() -> appJdbc.update("UPDATE training_plan_version SET snapshot = '{}'::jsonb")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> appJdbc.update("DELETE FROM training_plan_version")).isInstanceOf(DataAccessException.class);
        admin.update("UPDATE exercise SET name = 'Sentadilla renombrada' WHERE id = ?::uuid", SQUAT);
        try {
            assertThat(json(getAs(w.teacher(), "/api/v1/teacher/plans/" + plan + "/versions/1"), "$.content.blocks[0].weeks[0].sessions[0].exercises[0].exerciseName"))
                    .isEqualTo("Sentadilla con barra");
        } finally {
            admin.update("UPDATE exercise SET name = 'Sentadilla con barra' WHERE id = ?::uuid", SQUAT);
        }
    }

    @Test @DisplayName("catálogo: búsqueda de ejercicios y parámetros con unidad y rango; solo en el contexto de profesor")
    void catalog() throws Exception {
        World w = world();
        MvcResult ex = getAs(w.teacher(), "/api/v1/teacher/exercises?query=senta");
        assertThat(JsonPath.<List<String>>read(ex.getResponse().getContentAsString(), "$[*].name")).contains("Sentadilla con barra", "Sentadilla goblet");
        MvcResult params = getAs(w.teacher(), "/api/v1/teacher/prescription-parameters");
        assertThat(JsonPath.<List<String>>read(params.getResponse().getContentAsString(), "$[*].code")).containsExactly("sets", "reps", "duration_s", "load_kg");
        assertThat(getAs(w.link().student(), "/api/v1/teacher/exercises").getResponse().getStatus()).isEqualTo(404);
        MvcResult overview = getAs(w.teacher(), "/api/v1/teacher/overview");
        assertThat(json(overview, "$.activeStudents")).isEqualTo("1");
    }
}
