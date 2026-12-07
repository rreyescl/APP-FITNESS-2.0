package com.appfitness.planning;

import com.appfitness.planning.PlanModel.ExerciseView;
import com.appfitness.planning.PlanModel.ParameterView;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo central de ejercicios y de parámetros de prescripción (D-007, D-015). Solo lectura para los profesores. */
@Service
public class CatalogService {
    private final JdbcClient jdbc;

    CatalogService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<ExerciseView> exercises(String query) {
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        if (q.length() > 60) q = q.substring(0, 60);
        return jdbc.sql("SELECT id, name, kind, tutorial_url FROM exercise WHERE active AND lower(name) LIKE :q ORDER BY lower(name), id LIMIT 300")
                .param("q", "%" + q.replace("%", "").replace("_", "") + "%")
                .query(CatalogService::map).list();
    }

    @Transactional(readOnly = true)
    public Map<UUID, ExerciseView> exercisesById(java.util.Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return jdbc.sql("SELECT id, name, kind, tutorial_url FROM exercise WHERE active AND id IN (:ids)").param("ids", ids)
                .query(CatalogService::map).list().stream().collect(Collectors.toMap(ExerciseView::id, e -> e));
    }

    private static ExerciseView map(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        String url = rs.getString("tutorial_url");
        // Defensa adicional: la base ya restringe el formato; nunca se entrega una URL fuera de YouTube por HTTPS.
        return new ExerciseView(rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("kind"),
                com.appfitness.catalog.TutorialUrls.isAllowed(url) ? url : null);
    }

    @Transactional(readOnly = true)
    public List<ParameterView> parameters() {
        return jdbc.sql("SELECT code, label, unit, value_type, min_value, max_value FROM prescription_parameter ORDER BY sort_order")
                .query((rs, i) -> new ParameterView(rs.getString("code"), rs.getString("label"), rs.getString("unit"),
                        rs.getString("value_type"), rs.getBigDecimal("min_value"), rs.getBigDecimal("max_value"))).list();
    }
}
