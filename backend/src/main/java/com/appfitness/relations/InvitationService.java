package com.appfitness.relations;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.AdvisoryLocks;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.identity.EmailNormalizer;
import com.appfitness.identity.PersonDirectory;
import com.appfitness.identity.PersonDirectory.PersonSummary;
import com.appfitness.identity.TokenService;
import com.appfitness.mail.MailRequested;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Invitaciones (D-032 PR-20, ADR-T10 opción A). Reglas clave:
 * - Nada de lo que ve el profesor depende de si el correo tiene cuenta.
 * - El enlace guarda solo su huella. El correo de destino queda fijado.
 * - La aceptación es explícita, idempotente y exige una cuenta verificada con el mismo correo.
 * - Un rechazo se muestra al profesor como Pendiente hasta el vencimiento o la cancelación.
 */
@Service
public class InvitationService {
    public record InvitationView(UUID id, String email, String status, Instant expiresAt, Instant createdAt) {}

    public record PublicInvitation(String teacherDisplayName, String invitedEmail, Instant expiresAt) {}

    public enum AcceptOutcome { LINKED, ALREADY_LINKED, ALREADY_ACCEPTED }

    public record Acceptance(AcceptOutcome outcome, UUID linkId, String teacherDisplayName) {}

    private record Row(UUID id, UUID teacherId, String email, String status, OffsetDateTime expiresAt, OffsetDateTime createdAt,
                       OffsetDateTime lastSentAt, UUID acceptedBy, UUID linkId) {}

    private final JdbcClient jdbc;
    private final Clock clock;
    private final AppProperties props;
    private final AuditService audit;
    private final PersonDirectory people;
    private final AdvisoryLocks locks;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();

    InvitationService(JdbcClient jdbc, Clock clock, AppProperties props, AuditService audit, PersonDirectory people,
                      AdvisoryLocks locks, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.props = props;
        this.audit = audit;
        this.people = people;
        this.locks = locks;
        this.events = events;
    }

    private static final String COLUMNS = "id, teacher_id, invited_email, status, expires_at, created_at, last_sent_at, accepted_by, link_id";

    private static Row row(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new Row(rs.getObject("id", UUID.class), rs.getObject("teacher_id", UUID.class), rs.getString("invited_email"),
                rs.getString("status"), rs.getObject("expires_at", OffsetDateTime.class), rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("last_sent_at", OffsetDateTime.class), rs.getObject("accepted_by", UUID.class), rs.getObject("link_id", UUID.class));
    }

    /** Estado visible para el profesor: Pendiente, Aceptada, Vencida o Cancelada. Un rechazo sigue Pendiente. */
    private String visible(Row r, OffsetDateTime now) {
        return switch (r.status()) {
            case "ACCEPTED" -> "ACCEPTED";
            case "CANCELLED" -> "CANCELLED";
            default -> r.expiresAt().isAfter(now) ? "PENDING" : "EXPIRED";
        };
    }

    private InvitationView view(Row r, OffsetDateTime now) {
        return new InvitationView(r.id(), r.email(), visible(r, now), r.expiresAt().toInstant(), r.createdAt().toInstant());
    }

    // ---------------------------------------------------------------- profesor

    /** Crea o reenvía la invitación. La respuesta no depende de si el correo tiene cuenta. */
    @Transactional
    public InvitationView invite(UUID teacherId, String rawEmail) {
        String email = EmailNormalizer.normalize(rawEmail).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "email_invalid"));
        PersonSummary teacher = people.byId(teacherId).filter(PersonSummary::active)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found"));
        if (teacher.email().equals(email)) throw new ApiException(HttpStatus.BAD_REQUEST, "cannot_invite_self");

        locks.lock("invitation:" + teacherId + ":" + email);
        OffsetDateTime now = OffsetDateTime.now(clock);

        // Solo informa de la vinculación vigente del propio profesor con esa persona (PR-20.10).
        boolean linked = jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM teacher_student_link l JOIN person p ON p.id = l.student_id
                               WHERE l.teacher_id = :t AND p.email_normalized = :e AND l.status = 'ACTIVE')
                """).param("t", teacherId).param("e", email).query(Boolean.class).single();
        if (linked) throw new ApiException(HttpStatus.CONFLICT, "already_linked");

        Optional<Row> open = jdbc.sql("SELECT " + COLUMNS + " FROM invitation WHERE teacher_id = :t AND invited_email = :e AND status IN ('PENDING','DECLINED') FOR UPDATE")
                .param("t", teacherId).param("e", email).query(InvitationService::row).optional();

        if (open.isPresent()) {
            OffsetDateTime next = open.get().lastSentAt().plus(props.invitations().resendCooldown());
            if (next.isAfter(now)) throw limit(java.time.Duration.between(now, next).toSeconds() + 1);
        }
        int sentToday = jdbc.sql("SELECT count(*) FROM invitation_send WHERE teacher_id = :t AND sent_at > :since")
                .param("t", teacherId).param("since", now.minusHours(24)).query(Integer.class).single();
        if (sentToday >= props.invitations().dailyLimit()) throw limit(null);

        String token = newToken();
        byte[] hash = TokenService.hash(token);
        OffsetDateTime expires = now.plus(props.invitations().ttl());
        UUID id;
        String action;
        if (open.isPresent()) {
            id = open.get().id();
            action = "INVITATION_RESENT";
            jdbc.sql("UPDATE invitation SET token_hash = :h, status = 'PENDING', expires_at = :exp, last_sent_at = :now, updated_at = :now WHERE id = :id")
                    .param("h", hash).param("exp", expires).param("now", now).param("id", id).update();
        } else {
            int pending = jdbc.sql("SELECT count(*) FROM invitation WHERE teacher_id = :t AND status IN ('PENDING','DECLINED') AND expires_at > :now")
                    .param("t", teacherId).param("now", now).query(Integer.class).single();
            if (pending >= props.invitations().maxPending()) throw limit(null);
            id = UUID.randomUUID();
            action = "INVITATION_CREATED";
            jdbc.sql("""
                    INSERT INTO invitation (id, teacher_id, invited_email, status, token_hash, expires_at, created_at, updated_at, last_sent_at)
                    VALUES (:id, :t, :e, 'PENDING', :h, :exp, :now, :now, :now)
                    """).param("id", id).param("t", teacherId).param("e", email).param("h", hash).param("exp", expires).param("now", now).update();
        }
        jdbc.sql("INSERT INTO invitation_send (teacher_id, invitation_id, sent_at) VALUES (:t, :i, :now)")
                .param("t", teacherId).param("i", id).param("now", now).update();
        audit.record(teacherId, "TEACHER", action, "invitation", id.toString(), Outcome.SUCCESS);

        // El token va en el fragmento (#): no llega a registros de servidor ni a cabeceras Referer.
        String link = UriComponentsBuilder.fromUriString(props.publicBaseUrl()).path("/accept-invitation")
                .fragment("token=" + token).build().toUriString();
        events.publishEvent(new MailRequested(MailRequested.Kind.INVITATION, email, null, link, teacher.displayName()));
        return view(selectOwned(teacherId, id).orElseThrow(), now);
    }

    private ApiException limit(Long retryAfter) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "invitation_limit_reached", retryAfter);
    }

    private String newToken() {
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    private Optional<Row> selectOwned(UUID teacherId, UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM invitation WHERE id = :id AND teacher_id = :t")
                .param("id", id).param("t", teacherId).query(InvitationService::row).optional();
    }

    @Transactional(readOnly = true)
    public List<InvitationView> list(UUID teacherId, int page, int size) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int s = Math.max(1, Math.min(size, 100));
        return jdbc.sql("SELECT " + COLUMNS + " FROM invitation WHERE teacher_id = :t ORDER BY created_at DESC, id LIMIT :l OFFSET :o")
                .param("t", teacherId).param("l", s).param("o", (long) Math.max(0, page) * s)
                .query(InvitationService::row).list().stream().map(r -> view(r, now)).toList();
    }

    /** Cancelar es idempotente. Una invitación ajena o inexistente da la misma respuesta (404). */
    @Transactional
    public void cancel(UUID teacherId, UUID invitationId) {
        Row r = jdbc.sql("SELECT " + COLUMNS + " FROM invitation WHERE id = :id AND teacher_id = :t FOR UPDATE")
                .param("id", invitationId).param("t", teacherId).query(InvitationService::row).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found"));
        if ("CANCELLED".equals(r.status())) return;
        if ("ACCEPTED".equals(r.status())) throw new ApiException(HttpStatus.CONFLICT, "invitation_not_cancellable");
        OffsetDateTime now = OffsetDateTime.now(clock);
        jdbc.sql("UPDATE invitation SET status = 'CANCELLED', updated_at = :now WHERE id = :id").param("now", now).param("id", r.id()).update();
        audit.record(teacherId, "TEACHER", "INVITATION_CANCELLED", "invitation", r.id().toString(), Outcome.SUCCESS);
    }

    // ---------------------------------------------------------------- invitado

    private Optional<Row> byToken(String token, boolean lock) {
        if (token == null || token.isEmpty() || token.length() > 64) return Optional.empty();
        return jdbc.sql("SELECT " + COLUMNS + " FROM invitation WHERE token_hash = :h" + (lock ? " FOR UPDATE" : ""))
                .param("h", TokenService.hash(token)).query(InvitationService::row).optional();
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invitation_invalid");
    }

    private boolean actionable(Row r, OffsetDateTime now) {
        return ("PENDING".equals(r.status()) || "DECLINED".equals(r.status())) && r.expiresAt().isAfter(now);
    }

    /**
     * Datos mínimos para el invitado: quién invita, el correo fijado y el vencimiento. Idéntico exista o no la cuenta.
     * Vencida, cancelada, aceptada o desconocida dan la misma respuesta.
     */
    @Transactional(readOnly = true)
    public PublicInvitation actionable(String token) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Row r = byToken(token, false).filter(x -> actionable(x, now)).orElseThrow(InvitationService::invalid);
        String teacher = people.byId(r.teacherId()).map(PersonSummary::displayName).orElseThrow(InvitationService::invalid);
        return new PublicInvitation(teacher, r.email(), r.expiresAt().toInstant());
    }

    /** Rechazar no revela nada al profesor: el estado visible sigue Pendiente. Idempotente. */
    @Transactional
    public void decline(String token) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Row r = byToken(token, true).orElseThrow(InvitationService::invalid);
        if ("DECLINED".equals(r.status()) && r.expiresAt().isAfter(now)) return;
        if (!actionable(r, now)) throw invalid();
        jdbc.sql("UPDATE invitation SET status = 'DECLINED', updated_at = :now WHERE id = :id").param("now", now).param("id", r.id()).update();
        audit.record(null, "INVITEE", "INVITATION_DECLINED", "invitation", r.id().toString(), Outcome.SUCCESS);
    }

    /**
     * Aceptación explícita e idempotente. Exige una cuenta autenticada, verificada y con el correo fijado en la
     * invitación. Cualquier otro caso da la misma respuesta. Se bloquea la fila de la invitación: dos aceptaciones
     * simultáneas se serializan y crean una sola vinculación.
     */
    @Transactional
    public Acceptance accept(UUID personId, String token) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        PersonSummary me = people.byId(personId).filter(PersonSummary::active).orElseThrow(InvitationService::invalid);
        Row inv = byToken(token, true).orElseThrow(InvitationService::invalid);
        if (!inv.email().equals(me.email()) || inv.teacherId().equals(personId)) throw invalid();
        String teacherName = people.byId(inv.teacherId()).map(PersonSummary::displayName).orElseThrow(InvitationService::invalid);

        if ("ACCEPTED".equals(inv.status())) {
            if (personId.equals(inv.acceptedBy())) return new Acceptance(AcceptOutcome.ALREADY_ACCEPTED, inv.linkId(), teacherName);
            throw invalid();
        }
        if (!actionable(inv, now)) throw invalid();

        if (people.ensureStudentProfile(personId)) {
            audit.record(personId, "STUDENT", "STUDENT_PROFILE_ACTIVATED", "student_profile", personId.toString(), Outcome.SUCCESS);
        }
        UUID newLink = UUID.randomUUID();
        Optional<UUID> created = jdbc.sql("""
                INSERT INTO teacher_student_link (id, teacher_id, student_id, status, started_at, invitation_id)
                VALUES (:id, :t, :s, 'ACTIVE', :now, :inv)
                ON CONFLICT (teacher_id, student_id) WHERE status = 'ACTIVE' DO NOTHING
                RETURNING id
                """).param("id", newLink).param("t", inv.teacherId()).param("s", personId).param("now", now).param("inv", inv.id())
                .query(UUID.class).optional();
        UUID linkId = created.orElseGet(() -> jdbc.sql("SELECT id FROM teacher_student_link WHERE teacher_id = :t AND student_id = :s AND status = 'ACTIVE'")
                .param("t", inv.teacherId()).param("s", personId).query(UUID.class).single());
        jdbc.sql("UPDATE invitation SET status = 'ACCEPTED', accepted_by = :p, accepted_at = :now, link_id = :l, updated_at = :now WHERE id = :id")
                .param("p", personId).param("now", now).param("l", linkId).param("id", inv.id()).update();
        audit.record(personId, "STUDENT", "INVITATION_ACCEPTED", "invitation", inv.id().toString(), Outcome.SUCCESS);
        if (created.isPresent()) {
            audit.record(personId, "STUDENT", "LINK_CREATED", "teacher_student_link", linkId.toString(), Outcome.SUCCESS);
        }
        return new Acceptance(created.isPresent() ? AcceptOutcome.LINKED : AcceptOutcome.ALREADY_LINKED, linkId, teacherName);
    }
}
