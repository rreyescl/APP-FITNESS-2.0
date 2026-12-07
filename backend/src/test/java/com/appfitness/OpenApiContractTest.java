package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * APP-07 (ADR-T06): el contrato OpenAPI se genera del código y se guarda en backend/openapi/openapi-v1.json.
 * - Cualquier cambio respecto del guardado hace fallar la prueba hasta revisarlo (actualizar con -Dopenapi.update=true).
 * - Antes de eso se listan los cambios incompatibles (endpoints o campos eliminados, campos nuevos obligatorios).
 * - El contrato coincide con los endpoints reales registrados en Spring MVC.
 */
@TestPropertySource(properties = "springdoc.api-docs.enabled=true")
class OpenApiContractTest extends IntegrationTest {
    static final Path SAVED = Path.of("openapi", "openapi-v1.json");
    static final ObjectMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();

    @Autowired RequestMappingHandlerMapping handlers;

    private JsonNode generated() throws Exception {
        String body = mvc.perform(MockMvcRequestBuilders.get("/v3/api-docs").with(user("contract"))).andReturn().getResponse().getContentAsString();
        JsonNode node = JSON.readTree(body);
        // Datos que dependen del entorno, no del contrato.
        ((tools.jackson.databind.node.ObjectNode) node).remove("servers");
        return JSON.readTree(JSON.writeValueAsString(JSON.treeToValue(node, Object.class)));
    }

    private static String canonical(JsonNode n) throws Exception {
        return JSON.writeValueAsString(JSON.treeToValue(n, Object.class));
    }

    @Test @DisplayName("APP-07 el contrato generado coincide con el guardado y no tiene cambios incompatibles")
    void contractUnchanged() throws Exception {
        JsonNode now = generated();
        if (Boolean.getBoolean("openapi.update") || !Files.exists(SAVED)) {
            Files.createDirectories(SAVED.getParent());
            Files.writeString(SAVED, canonical(now) + "\n", StandardCharsets.UTF_8);
        }
        JsonNode saved = JSON.readTree(Files.readString(SAVED));
        List<String> breaking = incompatibilities(saved, now);
        assertThat(breaking).as("cambios incompatibles con el contrato guardado").isEmpty();
        assertThat(canonical(now)).as("el contrato cambió: revise y actualice con -Dopenapi.update=true").isEqualTo(canonical(saved));
    }

    @Test @DisplayName("APP-07 el detector encuentra cambios incompatibles reales (no es un trámite vacío)")
    void detectorWorks() throws Exception {
        JsonNode saved = generated();
        tools.jackson.databind.node.ObjectNode broken = (tools.jackson.databind.node.ObjectNode) saved.deepCopy();
        ((tools.jackson.databind.node.ObjectNode) broken.get("paths")).remove("/api/v1/me");
        tools.jackson.databind.node.ObjectNode schemas = (tools.jackson.databind.node.ObjectNode) broken.get("components").get("schemas");
        String someSchema = schemas.propertyNames().iterator().next();
        tools.jackson.databind.node.ObjectNode props = (tools.jackson.databind.node.ObjectNode) schemas.get(someSchema).get("properties");
        if (props != null && !props.isEmpty()) props.remove(props.propertyNames().iterator().next());
        List<String> found = incompatibilities(saved, broken);
        assertThat(found).anyMatch(s -> s.contains("/api/v1/me"));
        if (props != null) assertThat(found).anyMatch(s -> s.contains(someSchema));
    }

    @Test @DisplayName("APP-07 el contrato describe exactamente los endpoints reales de /api/v1")
    void contractMatchesRealEndpoints() throws Exception {
        Set<String> real = new TreeSet<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : handlers.getHandlerMethods().entrySet()) {
            if (!e.getValue().getBeanType().getPackageName().startsWith("com.appfitness")) continue;
            for (String path : e.getKey().getPatternValues()) {
                for (var m : e.getKey().getMethodsCondition().getMethods()) real.add(m.name() + " " + path);
            }
        }
        Set<String> documented = new TreeSet<>();
        JsonNode paths = generated().get("paths");
        for (String path : paths.propertyNames()) {
            for (String method : paths.get(path).propertyNames()) documented.add(method.toUpperCase() + " " + path);
        }
        assertThat(documented).isEqualTo(real);
        assertThat(real).allMatch(s -> s.contains(" /api/v1/"));
    }

    @Test @DisplayName("la documentación del contrato está desactivada fuera del perfil local y exige sesión")
    void docsRequireSession() throws Exception {
        assertThat(mvc.perform(MockMvcRequestBuilders.get("/v3/api-docs")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(MockMvcRequestBuilders.get("/swagger-ui/index.html").with(user("x"))).andReturn().getResponse().getStatus()).isEqualTo(404);
    }

    /** Cambios que rompen a un cliente existente. Añadir endpoints o campos opcionales es compatible. */
    static List<String> incompatibilities(JsonNode saved, JsonNode now) {
        List<String> out = new ArrayList<>();
        JsonNode oldPaths = saved.path("paths");
        JsonNode newPaths = now.path("paths");
        for (String path : oldPaths.propertyNames()) {
            for (String method : oldPaths.get(path).propertyNames()) {
                JsonNode n = newPaths.path(path).path(method);
                if (n.isMissingNode()) {
                    out.add("endpoint eliminado: " + method.toUpperCase() + " " + path);
                    continue;
                }
                for (String code : oldPaths.get(path).get(method).path("responses").propertyNames()) {
                    if (n.path("responses").path(code).isMissingNode()) out.add("respuesta eliminada: " + method.toUpperCase() + " " + path + " " + code);
                }
            }
        }
        JsonNode oldSchemas = saved.path("components").path("schemas");
        JsonNode newSchemas = now.path("components").path("schemas");
        for (String name : oldSchemas.propertyNames()) {
            JsonNode o = oldSchemas.get(name);
            JsonNode n = newSchemas.path(name);
            if (n.isMissingNode()) {
                out.add("esquema eliminado: " + name);
                continue;
            }
            for (String prop : o.path("properties").propertyNames()) {
                if (n.path("properties").path(prop).isMissingNode()) out.add("campo eliminado: " + name + "." + prop);
                else if (!o.path("properties").get(prop).path("type").equals(n.path("properties").get(prop).path("type"))) {
                    out.add("tipo cambiado: " + name + "." + prop);
                }
            }
            Set<String> oldRequired = new TreeSet<>();
            o.path("required").forEach(r -> oldRequired.add(r.asString()));
            for (Iterator<JsonNode> it = n.path("required").iterator(); it.hasNext(); ) {
                String r = it.next().asString();
                if (!oldRequired.contains(r)) out.add("campo nuevo obligatorio: " + name + "." + r);
            }
        }
        return out;
    }
}
