package com.appfitness.planning;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.planning.PlanModel.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Planificaciones del profesor.
 * - Solo el profesor propietario, con la vinculación vigente, puede ver y modificar (D-002, D-029). Todo lo ajeno o
 *   inexistente responde igual: 404.
 * - Cada guardado crea una versión integral nueva e inmutable (D-023, D-029 A2). Las anteriores se conservan.
 * - Publicar es una acción explícita sobre la última versión. Modificar una planificación publicada crea una versión
 *   en borrador; el alumno sigue viendo la última publicada hasta que se publique otra (D-029 A3).
 * - Si la estructura excede la vigencia, se advierte y se puede publicar confirmando (D-027, sexta aclaración B7).
 */
@Service
public class PlanService {
    private final JdbcClient jdbc;
    private final Clock clock;
    private final AuditService audit;
    private final CatalogService catalog;
    private final ObjectMapper json;

    PlanService(JdbcClient jdbc, Clock clock, AuditService audit, CatalogService catalog, ObjectMapper json) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.audit = audit;
        this.catalog = catalog;
        this.json = json;
    }

    private record PlanRow(UUID id, UUID linkId, UUID studentId, String studentName, int latest, Integer published, OffsetDateTime updatedAt) {}

    private static final String OWNED = """
            SELECT p.id, p.link_id, p.student_id, s.display_name AS student_name, p.latest_version, p.published_version, p.updated_at
            FROM training_plan p
            JOIN teacher_student_link l ON l.id = p.link_id AND l.status = 'ACTIVE'
            JOIN person s ON s.id = p.student_id
            WHERE p.teacher_id = :t
            """;

    private static PlanRow row(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new PlanRow(rs.getObject("id", UUID.class), rs.getObject("link_id", UUID.class), rs.getObject("student_id", UUID.class),
                rs.getString("student_name"), rs.getInt("latest_version"), (Integer) rs.getObject("published_version"),
                rs.getObject("updated_at", OffsetDateTime.class));
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found");
    }

    private PlanRow owned(UUID teacherId, UUID planId, boolean lock) {
        return jdbc.sql(OWNED + " AND p.id = :id" + (lock ? " FOR UPDATE OF p" : "")).param("t", teacherId).param("id", planId)
                .query(PlanService::row).optional().orElseThrow(PlanService::notFound);
    }

    static PlanStatus status(int latest, Integer published) {
        if (published == null) return PlanStatus.DRAFT;
        return published == latest ? PlanStatus.PUBLISHED : PlanStatus.PUBLISHED_WITH_CHANGES;
    }

    private record VersionRow(int version, String name, java.time.LocalDate start, java.time.LocalDate end,
                              OffsetDateTime createdAt, OffsetDateTime publishedAt, String snapshot) {}

    private Optional<VersionRow> version(UUID planId, int version) {
        return jdbc.sql("SELECT version, name, start_date, end_date, created_at, published_at, snapshot::text AS snapshot FROM training_plan_version WHERE plan_id = :p AND version = :v")
                .param("p", planId).param("v", version)
                .query((rs, i) -> new VersionRow(rs.getInt("version"), rs.getString("name"), rs.getObject("start_date", java.time.LocalDate.class),
                        rs.getObject("end_date", java.time.LocalDate.class), rs.getObject("created_at", OffsetDateTime.class),
                        rs.getObject("published_at", OffsetDateTime.class), rs.getString("snapshot"))).optional();
    }

    Snapshot parse(String snapshot) {
        return json.readValue(snapshot, Snapshot.class);
    }

    // ------------------------------------------------------------------ lectura

    @Transactional(readOnly = true)
    public List<PlanSummary> list(UUID teacherId, UUID linkId) {
        return summaries(teacherId, linkId == null ? "" : " AND p.link_id = :link", linkId);
    }

    private List<PlanSummary> summaries(UUID teacherId, String filter, UUID linkId) {
        var q = jdbc.sql("""
                SELECT p.id, p.link_id, s.display_name, v.name, v.start_date, v.end_date, p.latest_version, p.published_version, p.updated_at
                FROM training_plan p
                JOIN teacher_student_link l ON l.id = p.link_id AND l.status = 'ACTIVE'
                JOIN person s ON s.id = p.student_id
                JOIN training_plan_version v ON v.plan_id = p.id AND v.version = p.latest_version
                WHERE p.teacher_id = :t""" + filter + " ORDER BY p.updated_at DESC, p.id").param("t", teacherId);
        if (linkId != null) q = q.param("link", linkId);
        return q.query((rs, i) -> new PlanSummary(rs.getObject("id", UUID.class), rs.getObject("link_id", UUID.class),
                rs.getString("display_name"), rs.getString("name"), rs.getObject("start_date", java.time.LocalDate.class),
                rs.getObject("end_date", java.time.LocalDate.class), rs.getInt("latest_version"), (Integer) rs.getObject("published_version"),
                status(rs.getInt("latest_version"), (Integer) rs.getObject("published_version")),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant())).list();
    }

    /** Vinculación vigente del profesor; si no lo es, 404 uniforme. */
    private void requireActiveLink(UUID teacherId, UUID linkId) {
        boolean ok = jdbc.sql("SELECT EXISTS (SELECT 1 FROM teacher_student_link WHERE id = :l AND teacher_id = :t AND status = 'ACTIVE')")
                .param("l", linkId).param("t", teacherId).query(Boolean.class).single();
        if (!ok) throw notFound();
    }

    @Transactional(readOnly = true)
    public List<PlanSummary> listForLink(UUID teacherId, UUID linkId) {
        requireActiveLink(teacherId, linkId);
        return list(teacherId, linkId);
    }

    @Transactional(readOnly = true)
    public TeacherOverview overview(UUID teacherId) {
        int students = jdbc.sql("SELECT count(*) FROM teacher_student_link WHERE teacher_id = :t AND status = 'ACTIVE'")
                .param("t", teacherId).query(Integer.class).single();
        List<PlanSummary> all = list(teacherId, null);
        int published = (int) all.stream().filter(p -> p.publishedVersion() != null).count();
        int withDrafts = (int) all.stream().filter(p -> p.status() != PlanStatus.PUBLISHED).count();
        return new TeacherOverview(students, published, withDrafts, all.stream().limit(5).toList());
    }

    @Transactional(readOnly = true)
    public PlanDetail detail(UUID teacherId, UUID planId) {
        PlanRow p = owned(teacherId, planId, false);
        return detailOf(p);
    }

    private PlanDetail detailOf(PlanRow p) {
        VersionRow latest = version(p.id(), p.latest()).orElseThrow();
        List<VersionSummary> versions = jdbc.sql("SELECT version, name, start_date, end_date, created_at, published_at FROM training_plan_version WHERE plan_id = :p ORDER BY version DESC")
                .param("p", p.id())
                .query((rs, i) -> new VersionSummary(rs.getInt("version"), rs.getString("name"), rs.getObject("start_date", java.time.LocalDate.class),
                        rs.getObject("end_date", java.time.LocalDate.class), rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        Optional.ofNullable(rs.getObject("published_at", OffsetDateTime.class)).map(OffsetDateTime::toInstant).orElse(null))).list();
        Snapshot content = parse(latest.snapshot());
        return new PlanDetail(p.id(), p.linkId(), p.studentName(), p.latest(), p.published(), status(p.latest(), p.published()),
                content, versions, warnings(content));
    }

    @Transactional(readOnly = true)
    public VersionView versionView(UUID teacherId, UUID planId, int number) {
        PlanRow p = owned(teacherId, planId, false);
        VersionRow v = version(p.id(), number).orElseThrow(PlanService::notFound);
        return new VersionView(v.version(), v.createdAt().toInstant(),
                v.publishedAt() == null ? null : v.publishedAt().toInstant(), parse(v.snapshot()));
    }

    // ------------------------------------------------------------------ escritura

    @Transactional
    public PlanDetail create(UUID teacherId, UUID linkId, PlanContent content) {
        UUID studentId = jdbc.sql("SELECT student_id FROM teacher_student_link WHERE id = :l AND teacher_id = :t AND status = 'ACTIVE' FOR UPDATE")
                .param("l", linkId).param("t", teacherId).query(UUID.class).optional().orElseThrow(PlanService::notFound);
        Snapshot snapshot = snapshot(content);
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(clock);
        jdbc.sql("""
                INSERT INTO training_plan (id, teacher_id, student_id, link_id, latest_version, created_at, updated_at)
                VALUES (:id, :t, :s, :l, 1, :now, :now)
                """).param("id", id).param("t", teacherId).param("s", studentId).param("l", linkId).param("now", now).update();
        insertVersion(id, 1, snapshot, teacherId, now);
        audit.record(teacherId, "TEACHER", "PLAN_CREATED", "training_plan", id.toString(), Outcome.SUCCESS);
        return detailOf(owned(teacherId, id, false));
    }

    /** Guarda una versión nueva completa. {@code baseVersion} evita pisar cambios hechos en otra pestaña (409). */
    @Transactional
    public PlanDetail save(UUID teacherId, UUID planId, int baseVersion, PlanContent content) {
        PlanRow p = owned(teacherId, planId, true);
        if (p.latest() != baseVersion) throw new ApiException(HttpStatus.CONFLICT, "plan_version_conflict");
        Snapshot snapshot = snapshot(content);
        int next = p.latest() + 1;
        OffsetDateTime now = OffsetDateTime.now(clock);
        insertVersion(planId, next, snapshot, teacherId, now);
        jdbc.sql("UPDATE training_plan SET latest_version = :v, updated_at = :now WHERE id = :id")
                .param("v", next).param("now", now).param("id", planId).update();
        audit.record(teacherId, "TEACHER", "PLAN_VERSION_SAVED", "training_plan", planId + "@" + next, Outcome.SUCCESS);
        return detailOf(owned(teacherId, planId, false));
    }

    /** Publica la última versión. Idempotente si ya está publicada. */
    @Transactional
    public PlanDetail publish(UUID teacherId, UUID planId, int version, boolean acknowledgeWarnings) {
        PlanRow p = owned(teacherId, planId, true);
        if (p.latest() != version) throw new ApiException(HttpStatus.CONFLICT, "plan_version_conflict");
        if (p.published() != null && p.published() == version) return detailOf(p);
        Snapshot content = parse(version(planId, version).orElseThrow().snapshot());
        boolean hasExercises = content.blocks().stream().flatMap(b -> b.weeks().stream()).flatMap(w -> w.sessions().stream())
                .anyMatch(s -> !s.exercises().isEmpty());
        if (!hasExercises) throw new ApiException(HttpStatus.BAD_REQUEST, "plan_empty");
        if (!warnings(content).isEmpty() && !acknowledgeWarnings) throw new ApiException(HttpStatus.CONFLICT, "plan_warnings_not_acknowledged");
        OffsetDateTime now = OffsetDateTime.now(clock);
        jdbc.sql("UPDATE training_plan_version SET published_at = :now, published_by = :t WHERE plan_id = :p AND version = :v")
                .param("now", now).param("t", teacherId).param("p", planId).param("v", version).update();
        jdbc.sql("UPDATE training_plan SET published_version = :v, updated_at = :now WHERE id = :id")
                .param("v", version).param("now", now).param("id", planId).update();
        audit.record(teacherId, "TEACHER", "PLAN_PUBLISHED", "training_plan", planId + "@" + version, Outcome.SUCCESS);
        return detailOf(owned(teacherId, planId, false));
    }

    private void insertVersion(UUID planId, int version, Snapshot s, UUID author, OffsetDateTime now) {
        jdbc.sql("""
                INSERT INTO training_plan_version (plan_id, version, snapshot_format, snapshot, name, start_date, end_date, created_at, created_by)
                VALUES (:p, :v, :f, CAST(:snap AS jsonb), :name, :start, :end, :now, :by)
                """).param("p", planId).param("v", version).param("f", PlanModel.SNAPSHOT_FORMAT).param("snap", json.writeValueAsString(s))
                .param("name", s.name()).param("start", s.startDate()).param("end", s.endDate()).param("now", now).param("by", author).update();
    }

    // ------------------------------------------------------------------ validación y fotografía

    /** Advertencias que no bloquean (D-027 B7): la estructura de semanas no cabe en la vigencia. */
    static List<String> warnings(Snapshot s) {
        long days = ChronoUnit.DAYS.between(s.startDate(), s.endDate()) + 1;
        long weeks = s.blocks().stream().mapToLong(b -> b.weeks().size()).sum();
        return weeks * 7 > days ? List.of("structure_exceeds_validity") : List.of();
    }

    Snapshot snapshot(PlanContent c) {
        if (c.endDate().isBefore(c.startDate())) throw new ApiException(HttpStatus.BAD_REQUEST, "plan_dates_invalid");
        Set<UUID> ids = new HashSet<>();
        c.blocks().forEach(b -> b.weeks().forEach(w -> w.sessions().forEach(s -> s.exercises().forEach(e -> ids.add(e.exerciseId())))));
        Map<UUID, ExerciseView> exercises = catalog.exercisesById(ids);
        if (exercises.size() != ids.size()) throw new ApiException(HttpStatus.BAD_REQUEST, "exercise_unknown");
        Map<String, ParameterView> params = new LinkedHashMap<>();
        catalog.parameters().forEach(p -> params.put(p.code(), p));

        List<SnapshotBlock> blocks = new ArrayList<>();
        for (int bi = 0; bi < c.blocks().size(); bi++) {
            Block b = c.blocks().get(bi);
            List<SnapshotWeek> weeks = new ArrayList<>();
            for (int wi = 0; wi < b.weeks().size(); wi++) {
                List<SnapshotSession> sessions = new ArrayList<>();
                List<Session> source = b.weeks().get(wi).sessions();
                for (int si = 0; si < source.size(); si++) {
                    Session s = source.get(si);
                    List<SnapshotExercise> list = new ArrayList<>();
                    for (int ei = 0; ei < s.exercises().size(); ei++) {
                        PlannedExercise e = s.exercises().get(ei);
                        ExerciseView ex = exercises.get(e.exerciseId());
                        list.add(new SnapshotExercise(ei + 1, ex.id(), ex.name(), ex.kind(), prescription(e.prescription(), params),
                                blankToNull(e.notes()), ex.tutorialUrl()));
                    }
                    sessions.add(new SnapshotSession(si + 1, s.label().strip(), list));
                }
                weeks.add(new SnapshotWeek(wi + 1, sessions));
            }
            String name = b.name() == null || b.name().isBlank() ? "Bloque " + (bi + 1) : b.name().strip();
            blocks.add(new SnapshotBlock(bi + 1, name, weeks));
        }
        return new Snapshot(c.name().strip(), blankToNull(c.description()), c.startDate(), c.endDate(), blocks);
    }

    /** Solo parámetros del catálogo, con su tipo y rango (D-007). Se guardan en el orden del catálogo. */
    private static Map<String, BigDecimal> prescription(Map<String, BigDecimal> input, Map<String, ParameterView> params) {
        Map<String, BigDecimal> out = new LinkedHashMap<>();
        for (String code : input.keySet()) {
            if (!params.containsKey(code)) throw new ApiException(HttpStatus.BAD_REQUEST, "prescription_parameter_unknown");
        }
        for (ParameterView p : params.values()) {
            BigDecimal v = input.get(p.code());
            if (v == null) continue;
            if (v.compareTo(p.min()) < 0 || v.compareTo(p.max()) > 0) throw new ApiException(HttpStatus.BAD_REQUEST, "prescription_value_out_of_range");
            if ("INTEGER".equals(p.valueType()) && v.stripTrailingZeros().scale() > 0) throw new ApiException(HttpStatus.BAD_REQUEST, "prescription_value_not_integer");
            if (v.stripTrailingZeros().scale() > 2) throw new ApiException(HttpStatus.BAD_REQUEST, "prescription_value_out_of_range");
            out.put(p.code(), v.stripTrailingZeros().scale() < 0 ? v.setScale(0) : v.stripTrailingZeros());
        }
        return out;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
