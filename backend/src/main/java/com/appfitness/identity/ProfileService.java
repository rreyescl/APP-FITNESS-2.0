package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Activación explícita del perfil de profesor por una persona ya autenticada y verificada, sin crear otra cuenta (CA-07, CA-15). */
@Service
public class ProfileService {
    private final PersonRepository people;
    private final TeacherProfileRepository teachers;
    private final PersonDirectory directory;
    private final AuditService audit;
    private final AppProperties props;
    private final Clock clock;

    ProfileService(PersonRepository people, TeacherProfileRepository teachers, PersonDirectory directory,
                   AuditService audit, AppProperties props, Clock clock) {
        this.people = people;
        this.teachers = teachers;
        this.directory = directory;
        this.audit = audit;
        this.props = props;
        this.clock = clock;
    }

    /** Idempotente: si ya existe el perfil no registra otra aceptación. */
    @Transactional
    public void activateTeacher(UUID personId) {
        Person p = people.findById(personId).filter(Person::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "unauthenticated"));
        if (teachers.existsById(p.getId())) return;
        teachers.saveAndFlush(new TeacherProfile(p.getId(), Instant.now(clock)));
        directory.recordTerms(p.getId(), props.termsVersion());
        audit.record(p.getId(), "TEACHER", "TEACHER_PROFILE_ACTIVATED", "teacher_profile", p.getId().toString(), Outcome.SUCCESS);
    }
}
