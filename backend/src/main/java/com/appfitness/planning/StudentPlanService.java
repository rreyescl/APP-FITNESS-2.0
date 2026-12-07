package com.appfitness.planning;

import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.planning.PlanModel.StudentPlanSummary;
import com.appfitness.planning.PlanModel.StudentPlanView;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lo que ve el alumno (D-029): solo planificaciones publicadas, destinadas a él, de una vinculación vigente, y solo desde
 * la fecha de inicio de la versión publicada (antes no ve ni el título). Ve la última versión publicada, nunca un
 * borrador. Lo ajeno, lo no publicado y lo futuro responden igual: 404.
 */
@Service
public class StudentPlanService {
    private final JdbcClient jdbc;
    private final Clock clock;
    private final PlanService plans;
    private final ZoneId calendarZone;

    StudentPlanService(JdbcClient jdbc, Clock clock, PlanService plans, AppProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.plans = plans;
        String zone = props.planning() == null ? null : props.planning().calendarZone();
        this.calendarZone = zone == null || zone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zone);
    }

    /** Fecha de «hoy» para comprobar la fecha de inicio. La regla entre países sigue pendiente (OTR-07). */
    LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), calendarZone);
    }

    private static final String VISIBLE = """
            FROM training_plan p
            JOIN teacher_student_link l ON l.id = p.link_id AND l.status = 'ACTIVE'
            JOIN training_plan_version v ON v.plan_id = p.id AND v.version = p.published_version
            JOIN person t ON t.id = p.teacher_id
            WHERE p.student_id = :s AND p.published_version IS NOT NULL AND v.start_date <= :today
            """;

    @Transactional(readOnly = true)
    public List<StudentPlanSummary> list(UUID studentId) {
        return jdbc.sql("SELECT p.id, v.name, v.snapshot->>'description' AS description, v.start_date, v.end_date, t.display_name, v.version "
                        + VISIBLE + " ORDER BY v.start_date DESC, p.id")
                .param("s", studentId).param("today", today())
                .query((rs, i) -> new StudentPlanSummary(rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
                        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
                        rs.getString("display_name"), rs.getInt("version"))).list();
    }

    @Transactional(readOnly = true)
    public StudentPlanView view(UUID studentId, UUID planId) {
        record Row(String teacher, int version, String snapshot) {}
        Row r = jdbc.sql("SELECT t.display_name, v.version, v.snapshot::text AS snapshot " + VISIBLE + " AND p.id = :id")
                .param("s", studentId).param("today", today()).param("id", planId)
                .query((rs, i) -> new Row(rs.getString("display_name"), rs.getInt("version"), rs.getString("snapshot"))).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found"));
        return new StudentPlanView(planId, r.teacher(), r.version(), plans.parse(r.snapshot()));
    }
}
