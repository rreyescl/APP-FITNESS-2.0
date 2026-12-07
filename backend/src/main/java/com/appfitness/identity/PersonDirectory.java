package com.appfitness.identity;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Interfaz pública del módulo Identidad para los demás módulos. Solo expone lo mínimo, nunca entidades. */
@Service
public class PersonDirectory {
    public record PersonSummary(UUID id, String email, String displayName, boolean active) {}

    private final JdbcClient jdbc;
    private final Clock clock;

    PersonDirectory(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<PersonSummary> byId(UUID id) {
        return jdbc.sql("SELECT id, email_normalized, display_name, status FROM person WHERE id = :id")
                .param("id", id).query(PersonDirectory::map).optional();
    }

    @Transactional(readOnly = true)
    public Optional<PersonSummary> byEmail(String normalizedEmail) {
        return jdbc.sql("SELECT id, email_normalized, display_name, status FROM person WHERE email_normalized = :e")
                .param("e", normalizedEmail).query(PersonDirectory::map).optional();
    }

    @Transactional(readOnly = true)
    public boolean hasTeacherProfile(UUID personId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM teacher_profile t JOIN person p ON p.id = t.person_id WHERE t.person_id = :id AND p.status = 'ACTIVE')")
                .param("id", personId).query(Boolean.class).single();
    }

    @Transactional(readOnly = true)
    public boolean hasStudentProfile(UUID personId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM student_profile s JOIN person p ON p.id = s.person_id WHERE s.person_id = :id AND p.status = 'ACTIVE')")
                .param("id", personId).query(Boolean.class).single();
    }

    @Transactional(readOnly = true)
    public List<String> profiles(UUID personId) {
        List<String> out = new ArrayList<>();
        if (hasTeacherProfile(personId)) out.add("TEACHER");
        if (hasStudentProfile(personId)) out.add("STUDENT");
        return out;
    }

    /** El perfil de alumno solo nace al aceptar una invitación (D-019, D-032). @return true si se creó ahora. */
    @Transactional
    public boolean ensureStudentProfile(UUID personId) {
        return jdbc.sql("INSERT INTO student_profile (person_id, created_at) VALUES (:id, :at) ON CONFLICT DO NOTHING")
                .param("id", personId).param("at", OffsetDateTime.now(clock)).update() == 1;
    }

    @Transactional
    public void recordTerms(UUID personId, String version) {
        jdbc.sql("INSERT INTO terms_acceptance (id, person_id, version, accepted_at) VALUES (:id, :p, :v, :at)")
                .param("id", UUID.randomUUID()).param("p", personId).param("v", version)
                .param("at", OffsetDateTime.now(clock)).update();
    }

    private static PersonSummary map(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new PersonSummary(rs.getObject("id", UUID.class), rs.getString("email_normalized"),
                rs.getString("display_name"), "ACTIVE".equals(rs.getString("status")));
    }
}
