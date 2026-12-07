package com.appfitness.places;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.AdvisoryLocks;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.places.PlaceModel.*;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lugares de entrenamiento del alumno e inventario por lugar (P0 #4).
 * - Son datos del alumno (D-005, D-015 §1): solo él los crea, edita y archiva. Todo lo ajeno o inexistente responde 404.
 * - Los profesores con vinculación vigente solo consultan los lugares activos (P-02, P-03), sin autoría de los cambios.
 *   Al terminar la vinculación pierden el acceso de inmediato (D-030 §4).
 * - Los lugares se archivan, no se borran (P-05). El inventario se reemplaza entero y se aplica al momento (P-06).
 * - Los límites son configurables (P-09, af.places.*).
 */
@Service
public class PlaceService {
    private final JdbcClient jdbc;
    private final Clock clock;
    private final AuditService audit;
    private final AdvisoryLocks locks;
    private final AppProperties.Places limits;

    PlaceService(JdbcClient jdbc, Clock clock, AuditService audit, AdvisoryLocks locks, AppProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.audit = audit;
        this.locks = locks;
        this.limits = props.places();
    }

    private record PlaceRow(UUID id, String name, PlaceKind kind, int version, Instant createdAt, Instant updatedAt, Instant archivedAt) {}

    private static PlaceRow row(ResultSet rs, int i) throws SQLException {
        OffsetDateTime archived = rs.getObject("archived_at", OffsetDateTime.class);
        return new PlaceRow(rs.getObject("id", UUID.class), rs.getString("name"), PlaceKind.valueOf(rs.getString("kind")),
                rs.getInt("version"), rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant(), archived == null ? null : archived.toInstant());
    }

    private static final String COLUMNS = "SELECT id, name, kind, version, created_at, updated_at, archived_at FROM training_place";

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found");
    }

    // ------------------------------------------------------------------ catálogo

    @Transactional(readOnly = true)
    public List<EquipmentCategoryView> catalog() {
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, List<EquipmentItemView>> items = new LinkedHashMap<>();
        jdbc.sql("SELECT code, name FROM equipment_category ORDER BY sort_order, code").query((rs, i) -> {
            names.put(rs.getString("code"), rs.getString("name"));
            items.put(rs.getString("code"), new ArrayList<>());
            return null;
        }).list();
        jdbc.sql("SELECT code, category_code, name FROM equipment_item WHERE active ORDER BY sort_order, code").query((rs, i) -> {
            items.get(rs.getString("category_code")).add(new EquipmentItemView(rs.getString("code"), rs.getString("name")));
            return null;
        }).list();
        return names.entrySet().stream().map(e -> new EquipmentCategoryView(e.getKey(), e.getValue(), items.get(e.getKey()))).toList();
    }

    // ------------------------------------------------------------------ alumno

    @Transactional(readOnly = true)
    public List<PlaceView> list(UUID studentId, boolean includeArchived) {
        List<PlaceRow> rows = jdbc.sql(COLUMNS + " WHERE student_id = :s" + (includeArchived ? "" : " AND archived_at IS NULL")
                        + " ORDER BY archived_at IS NOT NULL, lower(name), id")
                .param("s", studentId).query(PlaceService::row).list();
        return rows.stream().map(this::studentView).toList();
    }

    @Transactional(readOnly = true)
    public PlaceView get(UUID studentId, UUID placeId) {
        return studentView(owned(studentId, placeId, false));
    }

    @Transactional
    public PlaceView create(UUID studentId, PlaceRequest r) {
        locks.lock("places:" + studentId);
        String name = validName(r.name());
        List<String> custom = validCustom(r.customEquipment());
        Set<String> equipment = validEquipment(r.equipment(), Set.of());
        int active = jdbc.sql("SELECT count(*) FROM training_place WHERE student_id = :s AND archived_at IS NULL")
                .param("s", studentId).query(Integer.class).single();
        if (active >= limits.maxPerStudent()) throw new ApiException(HttpStatus.CONFLICT, "place_limit_reached");
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(clock);
        try {
            jdbc.sql("INSERT INTO training_place (id, student_id, name, kind, version, created_at, updated_at) VALUES (:id, :s, :n, :k, 1, :now, :now)")
                    .param("id", id).param("s", studentId).param("n", name).param("k", r.kind().name()).param("now", now).update();
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "place_name_taken");
        }
        writeInventory(id, equipment, custom);
        audit.record(studentId, "STUDENT", "PLACE_CREATED", "training_place", id.toString(), Outcome.SUCCESS);
        return studentView(owned(studentId, id, false));
    }

    @Transactional
    public PlaceView update(UUID studentId, UUID placeId, int version, PlaceRequest r) {
        locks.lock("places:" + studentId);
        PlaceRow p = owned(studentId, placeId, true);
        if (p.archivedAt() != null) throw new ApiException(HttpStatus.CONFLICT, "place_archived");
        if (p.version() != version) throw new ApiException(HttpStatus.CONFLICT, "place_version_conflict");
        String name = validName(r.name());
        List<String> custom = validCustom(r.customEquipment());
        // Un elemento retirado del catálogo que ya estaba en el lugar se puede conservar; no se puede añadir de nuevo (P-01).
        Set<String> current = new HashSet<>(jdbc.sql("SELECT item_code FROM place_equipment WHERE place_id = :p")
                .param("p", placeId).query(String.class).list());
        Set<String> equipment = validEquipment(r.equipment(), current);
        try {
            jdbc.sql("UPDATE training_place SET name = :n, kind = :k, version = version + 1, updated_at = :now WHERE id = :id")
                    .param("n", name).param("k", r.kind().name()).param("now", OffsetDateTime.now(clock)).param("id", placeId).update();
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "place_name_taken");
        }
        jdbc.sql("DELETE FROM place_equipment WHERE place_id = :p").param("p", placeId).update();
        jdbc.sql("DELETE FROM place_custom_equipment WHERE place_id = :p").param("p", placeId).update();
        writeInventory(placeId, equipment, custom);
        audit.record(studentId, "STUDENT", "PLACE_UPDATED", "training_place", placeId.toString(), Outcome.SUCCESS);
        return studentView(owned(studentId, placeId, false));
    }

    /** Archiva el lugar. Idempotente: si ya estaba archivado, no cambia nada ni se audita de nuevo. */
    @Transactional
    public PlaceView archive(UUID studentId, UUID placeId) {
        locks.lock("places:" + studentId);
        PlaceRow p = owned(studentId, placeId, true);
        if (p.archivedAt() == null) {
            OffsetDateTime now = OffsetDateTime.now(clock);
            jdbc.sql("UPDATE training_place SET archived_at = :now, updated_at = :now, version = version + 1 WHERE id = :id")
                    .param("now", now).param("id", placeId).update();
            audit.record(studentId, "STUDENT", "PLACE_ARCHIVED", "training_place", placeId.toString(), Outcome.SUCCESS);
        }
        return studentView(owned(studentId, placeId, false));
    }

    // ------------------------------------------------------------------ profesor

    /** Lugares activos del alumno de una vinculación vigente del profesor. Si no lo es, 404 uniforme. */
    @Transactional(readOnly = true)
    public List<TeacherPlaceView> forTeacher(UUID teacherId, UUID linkId) {
        UUID studentId = jdbc.sql("SELECT student_id FROM teacher_student_link WHERE id = :l AND teacher_id = :t AND status = 'ACTIVE'")
                .param("l", linkId).param("t", teacherId).query(UUID.class).optional().orElseThrow(PlaceService::notFound);
        return jdbc.sql(COLUMNS + " WHERE student_id = :s AND archived_at IS NULL ORDER BY lower(name), id")
                .param("s", studentId).query(PlaceService::row).list().stream()
                .map(p -> new TeacherPlaceView(p.id(), p.name(), p.kind(), items(p.id()), custom(p.id()), p.updatedAt()))
                .toList();
    }

    // ------------------------------------------------------------------ auxiliares

    private PlaceRow owned(UUID studentId, UUID placeId, boolean lock) {
        return jdbc.sql(COLUMNS + " WHERE id = :id AND student_id = :s" + (lock ? " FOR UPDATE" : ""))
                .param("id", placeId).param("s", studentId).query(PlaceService::row).optional().orElseThrow(PlaceService::notFound);
    }

    private PlaceView studentView(PlaceRow p) {
        return new PlaceView(p.id(), p.name(), p.kind(), items(p.id()), custom(p.id()), p.version(), p.createdAt(), p.updatedAt(), p.archivedAt());
    }

    private List<PlaceItemView> items(UUID placeId) {
        return jdbc.sql("""
                SELECT i.code, i.name, i.category_code, i.active
                FROM place_equipment pe
                JOIN equipment_item i ON i.code = pe.item_code
                JOIN equipment_category c ON c.code = i.category_code
                WHERE pe.place_id = :p
                ORDER BY c.sort_order, i.sort_order, i.code""")
                .param("p", placeId)
                .query((rs, i) -> new PlaceItemView(rs.getString("code"), rs.getString("name"), rs.getString("category_code"), !rs.getBoolean("active")))
                .list();
    }

    private List<String> custom(UUID placeId) {
        return jdbc.sql("SELECT label FROM place_custom_equipment WHERE place_id = :p ORDER BY position")
                .param("p", placeId).query(String.class).list();
    }

    private void writeInventory(UUID placeId, Set<String> equipment, List<String> custom) {
        for (String code : equipment) {
            jdbc.sql("INSERT INTO place_equipment (place_id, item_code) VALUES (:p, :c)").param("p", placeId).param("c", code).update();
        }
        for (int i = 0; i < custom.size(); i++) {
            jdbc.sql("INSERT INTO place_custom_equipment (place_id, position, label) VALUES (:p, :o, :l)")
                    .param("p", placeId).param("o", i + 1).param("l", custom.get(i)).update();
        }
    }

    private String validName(String raw) {
        String name = raw.strip();
        if (name.isEmpty() || name.length() > limits.nameMaxLength()) throw new ApiException(HttpStatus.BAD_REQUEST, "place_name_invalid");
        return name;
    }

    private List<String> validCustom(List<String> raw) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String r : raw) {
            String label = r.strip();
            if (label.isEmpty() || label.length() > limits.labelMaxLength()) throw new ApiException(HttpStatus.BAD_REQUEST, "custom_equipment_invalid");
            if (!seen.add(label.toLowerCase(Locale.ROOT))) throw new ApiException(HttpStatus.BAD_REQUEST, "custom_equipment_duplicate");
            out.add(label);
        }
        if (out.size() > limits.maxCustomItems()) throw new ApiException(HttpStatus.BAD_REQUEST, "custom_equipment_limit");
        return out;
    }

    /** Solo elementos activos del catálogo, salvo los retirados que el lugar ya tenía ({@code kept}). */
    private Set<String> validEquipment(List<String> raw, Set<String> kept) {
        Set<String> codes = new LinkedHashSet<>(raw);
        if (codes.isEmpty()) return codes;
        Set<String> active = new HashSet<>(jdbc.sql("SELECT code FROM equipment_item WHERE active AND code IN (:c)")
                .param("c", codes).query(String.class).list());
        for (String c : codes) {
            if (!active.contains(c) && !kept.contains(c)) throw new ApiException(HttpStatus.BAD_REQUEST, "equipment_unknown");
        }
        return codes;
    }
}
