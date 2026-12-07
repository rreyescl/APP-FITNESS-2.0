package com.appfitness.relations;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.identity.PersonDirectory;
import com.appfitness.identity.PersonDirectory.PersonSummary;
import com.appfitness.mail.MailRequested;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vinculaciones profesor-alumno (D-030). Toda consulta y operación se filtra por la identidad autenticada, nunca por
 * datos del cliente: un recurso ajeno es indistinguible de uno inexistente (404). Finalizar conserva la identidad y el historial.
 */
@Service
public class LinkService {
    public record StudentView(UUID linkId, String displayName, Instant since) {}

    public record TeacherView(UUID linkId, String displayName, Instant since) {}

    private final JdbcClient jdbc;
    private final Clock clock;
    private final AuditService audit;
    private final PersonDirectory people;
    private final ApplicationEventPublisher events;

    LinkService(JdbcClient jdbc, Clock clock, AuditService audit, PersonDirectory people, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.audit = audit;
        this.people = people;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<StudentView> students(UUID teacherId) {
        return jdbc.sql("""
                SELECT l.id, p.display_name, l.started_at FROM teacher_student_link l JOIN person p ON p.id = l.student_id
                WHERE l.teacher_id = :t AND l.status = 'ACTIVE' ORDER BY l.started_at, l.id
                """).param("t", teacherId)
                .query((rs, i) -> new StudentView(rs.getObject("id", UUID.class), rs.getString("display_name"),
                        rs.getObject("started_at", OffsetDateTime.class).toInstant())).list();
    }

    @Transactional(readOnly = true)
    public StudentView student(UUID teacherId, UUID linkId) {
        return jdbc.sql("""
                SELECT l.id, p.display_name, l.started_at FROM teacher_student_link l JOIN person p ON p.id = l.student_id
                WHERE l.id = :id AND l.teacher_id = :t AND l.status = 'ACTIVE'
                """).param("id", linkId).param("t", teacherId)
                .query((rs, i) -> new StudentView(rs.getObject("id", UUID.class), rs.getString("display_name"),
                        rs.getObject("started_at", OffsetDateTime.class).toInstant())).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found"));
    }

    @Transactional(readOnly = true)
    public List<TeacherView> teachers(UUID studentId) {
        return jdbc.sql("""
                SELECT l.id, p.display_name, l.started_at FROM teacher_student_link l JOIN person p ON p.id = l.teacher_id
                WHERE l.student_id = :s AND l.status = 'ACTIVE' ORDER BY l.started_at, l.id
                """).param("s", studentId)
                .query((rs, i) -> new TeacherView(rs.getObject("id", UUID.class), rs.getString("display_name"),
                        rs.getObject("started_at", OffsetDateTime.class).toInstant())).list();
    }

    @Transactional
    public void endAsTeacher(UUID teacherId, UUID linkId) {
        end(teacherId, linkId, true);
    }

    @Transactional
    public void endAsStudent(UUID studentId, UUID linkId) {
        end(studentId, linkId, false);
    }

    /**
     * Finaliza con efecto inmediato. Idempotente. La persona debe ser la parte que corresponde al contexto:
     * una persona con ambos roles no puede terminar desde un contexto un vínculo que tiene en el otro.
     */
    private void end(UUID actorId, UUID linkId, boolean asTeacher) {
        String ownColumn = asTeacher ? "teacher_id" : "student_id";
        String otherColumn = asTeacher ? "student_id" : "teacher_id";
        record Row(UUID other, String status) {}
        Row r = jdbc.sql("SELECT " + otherColumn + " AS other, status FROM teacher_student_link WHERE id = :id AND " + ownColumn + " = :a FOR UPDATE")
                .param("id", linkId).param("a", actorId)
                .query((rs, i) -> new Row(rs.getObject("other", UUID.class), rs.getString("status"))).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found"));
        if ("ENDED".equals(r.status())) return;
        jdbc.sql("UPDATE teacher_student_link SET status = 'ENDED', ended_at = :now, ended_by = :a WHERE id = :id")
                .param("now", OffsetDateTime.now(clock)).param("a", actorId).param("id", linkId).update();
        audit.record(actorId, asTeacher ? "TEACHER" : "STUDENT", "LINK_ENDED", "teacher_student_link", linkId.toString(), Outcome.SUCCESS);
        Optional<PersonSummary> actor = people.byId(actorId);
        people.byId(r.other()).ifPresent(o -> events.publishEvent(new MailRequested(
                MailRequested.Kind.LINK_ENDED, o.email(), o.displayName(), null, actor.map(PersonSummary::displayName).orElse(""))));
    }
}
