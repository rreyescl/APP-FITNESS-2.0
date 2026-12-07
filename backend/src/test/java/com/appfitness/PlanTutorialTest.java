package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Tutoriales del catálogo en las planificaciones: se guardan en la fotografía de cada versión (D-023). */
class PlanTutorialTest extends IntegrationTest {
    static final String WITH = "10000000-0000-4000-8000-0000000000a1";
    static final String WITHOUT = "10000000-0000-4000-8000-0000000000a2";
    static final String URL_1 = "https://www.youtube.com/shorts/Tutorial0001";
    static final String URL_2 = "https://www.youtube.com/watch?v=Tutorial0002";

    @BeforeEach
    void catalog() {
        admin.update("DELETE FROM exercise WHERE name LIKE 'Prueba tutorial %'");
        admin.update("INSERT INTO exercise (id, name, kind, tutorial_url, source) VALUES (?::uuid, 'Prueba tutorial con video', 'UNSPECIFIED', ?, 'CATALOG_IMPORT')", WITH, URL_1);
        admin.update("INSERT INTO exercise (id, name, kind, source) VALUES (?::uuid, 'Prueba tutorial sin video', 'UNSPECIFIED', 'CATALOG_IMPORT')", WITHOUT);
    }

    @AfterEach
    void cleanup() {
        admin.update("DELETE FROM exercise WHERE name LIKE 'Prueba tutorial %'");
    }

    private static String body(String name) {
        return PlanningTest.content(name, "2026-12-01", "2026-12-31",
                PlanningTest.session("Día 1", PlanningTest.exercise(WITH, "{\"sets\":3,\"reps\":10}", null), PlanningTest.exercise(WITHOUT, "{\"sets\":2,\"reps\":8}", null)));
    }

    private String ex(MvcResult r, String path) throws Exception {
        Object v = JsonPath.read(r.getResponse().getContentAsString(), path);
        return v == null ? null : v.toString();
    }

    @Test @DisplayName("el catálogo muestra qué ejercicios tienen tutorial y permite buscar por nombre")
    void catalogShowsTutorial() throws Exception {
        Persona t = teacher("profe-tut@example.test", "Profe Tutoriales");
        MvcResult r = getAs(t, "/api/v1/teacher/exercises?query=prueba tutorial");
        List<Map<String, Object>> items = JsonPath.read(r.getResponse().getContentAsString(), "$");
        assertThat(items).extracting(m -> m.get("name")).containsExactly("Prueba tutorial con video", "Prueba tutorial sin video");
        assertThat(items.get(0).get("tutorialUrl")).isEqualTo(URL_1);
        assertThat(items.get(1).get("tutorialUrl")).isNull();
    }

    @Test @DisplayName("la fotografía guarda el tutorial; el profesor y el alumno lo ven; sin tutorial no hay URL; cambiar el catálogo no altera versiones anteriores")
    void snapshotKeepsTutorial() throws Exception {
        Persona t = teacher("profe-tut@example.test", "Profe Tutoriales");
        Linked l = newStudent(t, "alumna-tut@example.test", "Alumna Tutoriales");
        MvcResult created = postAs(t, "/api/v1/teacher/students/" + l.linkId() + "/plans", body("Con tutoriales"));
        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        String plan = json(created, "$.id");
        String base = "$.content.blocks[0].weeks[0].sessions[0].exercises";
        assertThat(ex(created, base + "[0].tutorialUrl")).isEqualTo(URL_1);
        assertThat(ex(created, base + "[1].tutorialUrl")).isNull();
        assertThat(admin.queryForObject("SELECT snapshot_format FROM training_plan_version", Integer.class)).isEqualTo(2);
        postAs(t, "/api/v1/teacher/plans/" + plan + "/publication", "{\"version\":1,\"acknowledgeWarnings\":false}");

        MvcResult student = getAs(l.student(), "/api/v1/student/plans/" + plan);
        assertThat(ex(student, base + "[0].tutorialUrl")).isEqualTo(URL_1);
        assertThat(ex(student, base + "[1].tutorialUrl")).isNull();

        // El catálogo cambia: la versión 1 conserva la URL anterior; una versión nueva toma la actual.
        admin.update("UPDATE exercise SET tutorial_url = ? WHERE id = ?::uuid", URL_2, WITH);
        assertThat(ex(getAs(t, "/api/v1/teacher/plans/" + plan + "/versions/1"), base + "[0].tutorialUrl")).isEqualTo(URL_1);
        assertThat(ex(getAs(l.student(), "/api/v1/student/plans/" + plan), base + "[0].tutorialUrl")).isEqualTo(URL_1);
        putAs(t, "/api/v1/teacher/plans/" + plan + "/draft", "{\"baseVersion\":1,\"content\":" + body("Con tutoriales v2") + "}");
        postAs(t, "/api/v1/teacher/plans/" + plan + "/publication", "{\"version\":2,\"acknowledgeWarnings\":false}");
        assertThat(ex(getAs(l.student(), "/api/v1/student/plans/" + plan), base + "[0].tutorialUrl")).isEqualTo(URL_2);
        assertThat(ex(getAs(t, "/api/v1/teacher/plans/" + plan + "/versions/1"), base + "[0].tutorialUrl")).isEqualTo(URL_1);

        // Retirar un ejercicio del catálogo tampoco altera lo guardado; solo impide usarlo en versiones nuevas.
        admin.update("UPDATE exercise SET active = false WHERE id = ?::uuid", WITH);
        assertThat(ex(getAs(l.student(), "/api/v1/student/plans/" + plan), base + "[0].exerciseName")).isEqualTo("Prueba tutorial con video");
        assertThat(putAs(t, "/api/v1/teacher/plans/" + plan + "/draft", "{\"baseVersion\":2,\"content\":" + body("v3") + "}").getResponse().getContentAsString())
                .contains("exercise_unknown");
    }

    @Test @DisplayName("seguridad: el alumno no consulta el catálogo ni planificaciones ajenas; otro profesor no ve los tutoriales de una planificación ajena")
    void security() throws Exception {
        Persona t = teacher("profe-tut@example.test", "Profe Tutoriales");
        Linked l = newStudent(t, "alumna-tut@example.test", "Alumna Tutoriales");
        String plan = json(postAs(t, "/api/v1/teacher/students/" + l.linkId() + "/plans", body("Privada")), "$.id");
        postAs(t, "/api/v1/teacher/plans/" + plan + "/publication", "{\"version\":1,\"acknowledgeWarnings\":false}");
        for (String path : List.of("/api/v1/teacher/exercises", "/api/v1/teacher/exercises?query=prueba", "/api/v1/teacher/prescription-parameters")) {
            assertThat(getAs(l.student(), path).getResponse().getStatus()).as(path).isEqualTo(404);
        }
        Persona other = teacher("otro-tut@example.test", "Otro Profe");
        Linked otherStudent = newStudent(other, "otra-tut@example.test", "Otra Alumna");
        MvcResult a = getAs(other, "/api/v1/teacher/plans/" + plan);
        MvcResult b = getAs(otherStudent.student(), "/api/v1/student/plans/" + plan);
        assertThat(a.getResponse().getStatus()).isEqualTo(404);
        assertThat(b.getResponse().getStatus()).isEqualTo(404);
        assertThat(a.getResponse().getContentAsString() + b.getResponse().getContentAsString()).doesNotContain("youtube");
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/teacher/exercises")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }
}
