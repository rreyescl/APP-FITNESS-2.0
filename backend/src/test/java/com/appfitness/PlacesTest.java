package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Lugares de entrenamiento e inventario (P0 #4): D-005, D-015, D-014, D-030 y P-01 a P-10.
 * Propiedad del alumno, consulta de solo lectura por profesores con vinculación vigente, 404 uniforme para lo ajeno.
 * PostgreSQL real y datos ficticios.
 */
class PlacesTest extends IntegrationTest {
    static final String BASE = "/api/v1/student/places";

    static String place(String name, String kind, List<String> equipment, List<String> custom) {
        return "{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\",\"equipment\":" + list(equipment) + ",\"customEquipment\":" + list(custom) + "}";
    }

    static String update(int version, String name, String kind, List<String> equipment, List<String> custom) {
        return place(name, kind, equipment, custom).replaceFirst("\\{", "{\"version\":" + version + ",");
    }

    static String list(List<String> xs) {
        return "[" + String.join(",", xs.stream().map(x -> "\"" + x + "\"").toList()) + "]";
    }

    record World(Persona teacher, Linked link) {}

    World world() throws Exception {
        Persona t = teacher("profe-lugares@example.test", "Profe Lugares");
        return new World(t, newStudent(t, "alumna-lugares@example.test", "Alumna Lugares"));
    }

    String create(Persona student, String body) throws Exception {
        MvcResult r = postAs(student, BASE, body);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return json(r, "$.id");
    }

    int status(MvcResult r) {
        return r.getResponse().getStatus();
    }

    String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString();
    }

    @Test @DisplayName("catálogo central con las categorías de D-005; requiere sesión")
    void catalog() throws Exception {
        World w = world();
        MvcResult r = getAs(w.link().student(), "/api/v1/equipment-catalog");
        assertThat(status(r)).isEqualTo(200);
        assertThat(json(r, "$.length()")).isEqualTo("6");
        assertThat(json(r, "$[0].name")).isEqualTo("Máquinas de musculación");
        assertThat(body(r)).contains("\"code\":\"dumbbells\"", "Rack o jaula de potencia", "SkiErg", "Bandas elásticas");
        assertThat(status(getAs(w.teacher(), "/api/v1/equipment-catalog"))).isEqualTo(200);
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/equipment-catalog"))
                .andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test @DisplayName("recorrido del alumno: crear con inventario vacío, editar, conservar orden y archivar sin borrar")
    void studentFlow() throws Exception {
        World w = world();
        Persona s = w.link().student();
        String home = create(s, place("Casa", "HOME", List.of(), List.of()));
        assertThat(json(getAs(s, BASE + "/" + home), "$.equipment.length()")).isEqualTo("0");
        String gym = create(s, place("  Gimnasio Centro  ", "GYM", List.of("dumbbells", "power_rack", "dumbbells"), List.of("Barra hexagonal", "Step")));
        MvcResult g = getAs(s, BASE + "/" + gym);
        assertThat(json(g, "$.name")).isEqualTo("Gimnasio Centro");
        assertThat(json(g, "$.version")).isEqualTo("1");
        assertThat(json(g, "$.equipment.length()")).as("sin duplicados").isEqualTo("2");
        assertThat(json(g, "$.equipment[0].code")).as("orden del catálogo").isEqualTo("dumbbells");
        assertThat(json(g, "$.customEquipment")).isEqualTo("[\"Barra hexagonal\",\"Step\"]");
        assertThat(body(g)).doesNotContain("studentId", "student_id");

        MvcResult u = putAs(s, BASE + "/" + gym, update(1, "Gimnasio Centro", "CENTER", List.of("treadmill"), List.of("Step")));
        assertThat(status(u)).as(body(u)).isEqualTo(200);
        assertThat(json(u, "$.version")).isEqualTo("2");
        assertThat(json(u, "$.kind")).isEqualTo("CENTER");
        assertThat(json(u, "$.equipment[*].code")).isEqualTo("[\"treadmill\"]");
        assertThat(json(u, "$.customEquipment")).isEqualTo("[\"Step\"]");

        MvcResult a = postAs(s, BASE + "/" + gym + "/archive", "{}");
        assertThat(status(a)).isEqualTo(200);
        assertThat(json(a, "$.archivedAt")).isNotEqualTo("null");
        assertThat(status(postAs(s, BASE + "/" + gym + "/archive", "{}"))).as("idempotente").isEqualTo(200);
        assertThat(json(getAs(s, BASE), "$[*].name")).isEqualTo("[\"Casa\"]");
        assertThat(json(getAs(s, BASE + "?includeArchived=true"), "$[*].name")).isEqualTo("[\"Casa\",\"Gimnasio Centro\"]");
        assertThat(status(getAs(s, BASE + "/" + gym))).as("el archivado se sigue pudiendo consultar").isEqualTo(200);
        assertThat(body(putAs(s, BASE + "/" + gym, update(3, "Otro", "GYM", List.of(), List.of())))).contains("place_archived");
        // P-05: se conserva el lugar y su inventario; el nombre queda libre para un lugar activo nuevo.
        assertThat(admin.queryForObject("SELECT count(*) FROM training_place", Integer.class)).isEqualTo(2);
        assertThat(admin.queryForObject("SELECT count(*) FROM place_equipment WHERE place_id = ?::uuid", Integer.class, gym)).isEqualTo(1);
        create(s, place("gimnasio centro", "GYM", List.of(), List.of()));
    }

    @Test @DisplayName("P-02/P-03: los profesores con vinculación vigente consultan solo los lugares activos, sin versión ni autoría")
    void teacherReadOnly() throws Exception {
        World w = world();
        Persona s = w.link().student();
        Persona second = teacher("segundo-profe@example.test", "Segundo Profe");
        Linked secondLink = linkExisting(second, s);
        String gym = create(s, place("Gimnasio", "GYM", List.of("dumbbells", "kettlebells"), List.of("Barra hexagonal")));
        String old = create(s, place("Antiguo", "OTHER", List.of(), List.of()));
        postAs(s, BASE + "/" + old + "/archive", "{}");

        for (MvcResult r : List.of(getAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/places"),
                getAs(second, "/api/v1/teacher/students/" + secondLink.linkId() + "/places"))) {
            assertThat(status(r)).isEqualTo(200);
            assertThat(json(r, "$[*].name")).isEqualTo("[\"Gimnasio\"]");
            assertThat(json(r, "$[0].equipment[*].code")).isEqualTo("[\"dumbbells\",\"kettlebells\"]");
            assertThat(json(r, "$[0].customEquipment")).isEqualTo("[\"Barra hexagonal\"]");
            assertThat(body(r)).doesNotContain("version", "createdAt", "archivedAt", "studentId", "createdBy", "updatedBy", "profe");
        }
        // Sin permisos de escritura: las rutas del alumno no existen para quien solo es profesor, y no hay rutas de escritura de profesor.
        MvcResult missing = getAs(w.teacher(), BASE + "/" + UUID.randomUUID());
        for (MvcResult r : List.of(
                postAs(w.teacher(), BASE, place("Intruso", "GYM", List.of(), List.of())),
                putAs(w.teacher(), BASE + "/" + gym, update(1, "Cambiado", "GYM", List.of(), List.of())),
                postAs(w.teacher(), BASE + "/" + gym + "/archive", "{}"),
                getAs(w.teacher(), BASE + "/" + gym),
                putAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/places", "{}"),
                postAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/places", place("X", "GYM", List.of(), List.of())))) {
            assertThat(status(r)).as(body(r)).isIn(404, 405);
        }
        assertThat(status(missing)).isEqualTo(404);
        assertThat(json(getAs(s, BASE + "/" + gym), "$.name")).isEqualTo("Gimnasio");
        assertThat(admin.queryForObject("SELECT count(*) FROM training_place", Integer.class)).isEqualTo(2);
    }

    @Test @DisplayName("aislamiento: otro alumno, otro profesor o la vinculación de otro reciben el mismo 404 y no cambia nada")
    void isolation() throws Exception {
        World w = world();
        Persona s = w.link().student();
        String gym = create(s, place("Gimnasio privado", "GYM", List.of("dumbbells"), List.of()));
        Persona other = teacher("otro-profe-lugares@example.test", "Otro Profe");
        Linked otherLink = newStudent(other, "otro-alumno-lugares@example.test", "Otro Alumno");
        Linked sibling = newStudent(w.teacher(), "hermana-lugares@example.test", "Otra Alumna");
        MvcResult missing = getAs(otherLink.student(), BASE + "/" + UUID.randomUUID());
        for (MvcResult r : List.of(
                getAs(otherLink.student(), BASE + "/" + gym),
                putAs(otherLink.student(), BASE + "/" + gym, update(1, "Robado", "GYM", List.of(), List.of())),
                postAs(otherLink.student(), BASE + "/" + gym + "/archive", "{}"),
                getAs(sibling.student(), BASE + "/" + gym),
                putAs(sibling.student(), BASE + "/" + gym, update(1, "Robado", "GYM", List.of(), List.of())),
                getAs(other, "/api/v1/teacher/students/" + w.link().linkId() + "/places"),
                getAs(other, "/api/v1/teacher/students/" + UUID.randomUUID() + "/places"),
                getAs(s, "/api/v1/teacher/students/" + w.link().linkId() + "/places"))) {
            assertThat(status(r)).isEqualTo(404);
            assertThat(normalized(r)).isEqualTo(normalized(missing));
        }
        assertThat(body(getAs(otherLink.student(), BASE))).isEqualTo("[]");
        assertThat(body(getAs(sibling.student(), BASE))).isEqualTo("[]");
        assertThat(body(getAs(w.teacher(), "/api/v1/teacher/students/" + sibling.linkId() + "/places"))).isEqualTo("[]");
        assertThat(json(getAs(s, BASE + "/" + gym), "$.name")).isEqualTo("Gimnasio privado");
        assertThat(json(getAs(s, BASE + "/" + gym), "$.version")).isEqualTo("1");
        // Campos de propiedad enviados por el cliente se ignoran.
        String forged = place("Con campos forjados", "GYM", List.of(), List.of()).replaceFirst("\\{", "{\"studentId\":\"x\",\"id\":\"y\",");
        assertThat(status(postAs(otherLink.student(), BASE, forged))).isEqualTo(201);
        assertThat(body(getAs(s, BASE))).doesNotContain("Con campos forjados");
    }

    @Test @DisplayName("D-030: al terminar la vinculación el profesor pierde el acceso de inmediato y no se borra nada")
    void endedLink() throws Exception {
        World w = world();
        create(w.link().student(), place("Casa", "HOME", List.of("mats"), List.of()));
        String path = "/api/v1/teacher/students/" + w.link().linkId() + "/places";
        assertThat(status(getAs(w.teacher(), path))).isEqualTo(200);
        postAs(w.link().student(), "/api/v1/student/teachers/" + w.link().linkId() + "/termination", "{}");
        assertThat(status(getAs(w.teacher(), path))).isEqualTo(404);
        assertThat(json(getAs(w.link().student(), BASE), "$[*].name")).isEqualTo("[\"Casa\"]");
        // Una vinculación nueva ve el estado actual (D-030 §12).
        Linked again = linkExisting(w.teacher(), w.link().student());
        assertThat(json(getAs(w.teacher(), "/api/v1/teacher/students/" + again.linkId() + "/places"), "$[*].name")).isEqualTo("[\"Casa\"]");
        assertThat(status(getAs(w.teacher(), path))).as("la vinculación anterior sigue sin acceso").isEqualTo(404);
    }

    @Test @DisplayName("validación: catálogo desconocido o inactivo, nombre, etiquetas y límites configurables (P-09)")
    void validation() throws Exception {
        World w = world();
        Persona s = w.link().student();
        assertThat(body(postAs(s, BASE, place("A", "GYM", List.of("no_existe"), List.of())))).contains("equipment_unknown");
        assertThat(body(postAs(s, BASE, place("   ", "GYM", List.of(), List.of())))).contains("place_name_invalid");
        assertThat(body(postAs(s, BASE, place("x".repeat(81), "GYM", List.of(), List.of())))).contains("place_name_invalid");
        assertThat(status(postAs(s, BASE, place("x".repeat(80), "GYM", List.of(), List.of())))).isEqualTo(201);
        assertThat(body(postAs(s, BASE, place("B", "GARAGE", List.of(), List.of())))).contains("malformed_request");
        assertThat(body(postAs(s, BASE, "{\"name\":\"B\",\"kind\":\"GYM\"}"))).contains("validation_error");
        assertThat(body(postAs(s, BASE, place("B", "GYM", List.of(), List.of("y".repeat(61)))))).contains("custom_equipment_invalid");
        assertThat(body(postAs(s, BASE, place("B", "GYM", List.of(), List.of(" "))))).contains("custom_equipment_invalid");
        assertThat(body(postAs(s, BASE, place("B", "GYM", List.of(), List.of("Step", "step"))))).contains("custom_equipment_duplicate");
        List<String> thirty = new ArrayList<>();
        for (int i = 1; i <= 31; i++) thirty.add("Elemento " + i);
        assertThat(body(postAs(s, BASE, place("B", "GYM", List.of(), thirty)))).contains("custom_equipment_limit");
        assertThat(status(postAs(s, BASE, place("B", "GYM", List.of(), thirty.subList(0, 30))))).isEqualTo(201);
        assertThat(body(postAs(s, BASE, place("b", "HOME", List.of(), List.of())))).as("único sin distinguir mayúsculas").contains("place_name_taken");
        for (int i = 3; i <= 20; i++) create(s, place("Lugar " + i, "OTHER", List.of(), List.of()));
        assertThat(body(postAs(s, BASE, place("Lugar 21", "OTHER", List.of(), List.of())))).contains("place_limit_reached");
        String any = json(getAs(s, BASE), "$[0].id");
        postAs(s, BASE + "/" + any + "/archive", "{}");
        assertThat(status(postAs(s, BASE, place("Lugar 21", "OTHER", List.of(), List.of())))).as("el límite cuenta los activos").isEqualTo(201);
        assertThat(admin.queryForObject("SELECT count(*) FROM training_place", Integer.class)).isEqualTo(21);
    }

    @Test @DisplayName("P-01: un elemento retirado del catálogo no se puede añadir, pero el lugar que ya lo tenía lo conserva marcado")
    void retiredItem() throws Exception {
        World w = world();
        Persona s = w.link().student();
        String gym = create(s, place("Gimnasio", "GYM", List.of("skierg"), List.of()));
        admin.update("UPDATE equipment_item SET active = false WHERE code = 'skierg'");
        try {
            assertThat(body(getAs(s, "/api/v1/equipment-catalog"))).doesNotContain("skierg");
            assertThat(json(getAs(s, BASE + "/" + gym), "$.equipment[0].retired")).isEqualTo("true");
            assertThat(body(postAs(s, BASE, place("Nuevo", "GYM", List.of("skierg"), List.of())))).contains("equipment_unknown");
            MvcResult keep = putAs(s, BASE + "/" + gym, update(1, "Gimnasio", "GYM", List.of("skierg", "rower"), List.of()));
            assertThat(status(keep)).as(body(keep)).isEqualTo(200);
            MvcResult drop = putAs(s, BASE + "/" + gym, update(2, "Gimnasio", "GYM", List.of("rower"), List.of()));
            assertThat(status(drop)).isEqualTo(200);
            assertThat(body(putAs(s, BASE + "/" + gym, update(3, "Gimnasio", "GYM", List.of("skierg"), List.of())))).contains("equipment_unknown");
            assertThat(admin.queryForObject("SELECT count(*) FROM equipment_item WHERE code = 'skierg'", Integer.class)).as("no se borra").isEqualTo(1);
        } finally {
            admin.update("UPDATE equipment_item SET active = true WHERE code = 'skierg'");
        }
    }

    @Test @DisplayName("concurrencia: versión antigua rechazada; ediciones simultáneas: una gana y las demás reciben 409; altas simultáneas respetan nombre y límite")
    void concurrency() throws Exception {
        World w = world();
        Persona s = w.link().student();
        String gym = create(s, place("Gimnasio", "GYM", List.of(), List.of()));
        assertThat(body(putAs(s, BASE + "/" + gym, update(7, "Gimnasio", "GYM", List.of(), List.of())))).contains("place_version_conflict");
        List<Callable<Integer>> edits = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            int k = i;
            edits.add(() -> status(putAs(s, BASE + "/" + gym, update(1, "Gimnasio", "GYM", List.of(k % 2 == 0 ? "rower" : "treadmill"), List.of("Pestaña " + k)))));
        }
        List<Integer> r = parallel(edits);
        assertThat(r.stream().filter(c -> c == 200).count()).isEqualTo(1);
        assertThat(r.stream().filter(c -> c == 409).count()).isEqualTo(4);
        assertThat(json(getAs(s, BASE + "/" + gym), "$.version")).isEqualTo("2");
        assertThat(admin.queryForObject("SELECT count(*) FROM place_custom_equipment WHERE place_id = ?::uuid", Integer.class, gym)).isEqualTo(1);

        List<Callable<Integer>> creates = new ArrayList<>();
        for (int i = 0; i < 5; i++) creates.add(() -> status(postAs(s, BASE, place("Duplicado", "HOME", List.of(), List.of()))));
        List<Integer> c = parallel(creates);
        assertThat(c.stream().filter(x -> x == 201).count()).isEqualTo(1);
        assertThat(c.stream().filter(x -> x == 409).count()).isEqualTo(4);
    }

    @Test @DisplayName("P-10: se auditan alta, edición y archivado del alumno, sin etiquetas libres ni nombres del lugar; las consultas no")
    void audit() throws Exception {
        World w = world();
        Persona s = w.link().student();
        admin.update("DELETE FROM audit_event");
        String gym = create(s, place("Gimnasio Secreto", "GYM", List.of("dumbbells"), List.of("Etiqueta-Privada")));
        putAs(s, BASE + "/" + gym, update(1, "Gimnasio Secreto", "GYM", List.of(), List.of("Etiqueta-Privada")));
        postAs(s, BASE + "/" + gym + "/archive", "{}");
        postAs(s, BASE + "/" + gym + "/archive", "{}");
        getAs(s, BASE);
        getAs(w.teacher(), "/api/v1/teacher/students/" + w.link().linkId() + "/places");
        assertThat(admin.queryForList("SELECT action FROM audit_event ORDER BY id", String.class))
                .containsExactly("PLACE_CREATED", "PLACE_UPDATED", "PLACE_ARCHIVED");
        assertThat(admin.queryForList("SELECT DISTINCT context || ':' || resource_type || ':' || resource_id FROM audit_event", String.class))
                .containsExactly("STUDENT:training_place:" + gym);
        assertThat(admin.queryForObject("SELECT count(*) FROM audit_event a WHERE a::text ILIKE '%Etiqueta-Privada%' OR a::text ILIKE '%Secreto%'", Integer.class))
                .isZero();
    }

    @Test @DisplayName("P-05: el motor impide borrar lugares con el rol de la aplicación")
    void noDeleteGrant() throws Exception {
        World w = world();
        create(w.link().student(), place("Casa", "HOME", List.of(), List.of()));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> appJdbc.update("DELETE FROM training_place"))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }
}
