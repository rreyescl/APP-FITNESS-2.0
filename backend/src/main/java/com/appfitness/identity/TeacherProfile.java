package com.appfitness.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "teacher_profile")
public class TeacherProfile {
    @Id
    @Column(name = "person_id")
    private UUID personId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TeacherProfile() {}

    public TeacherProfile(UUID personId, Instant now) {
        this.personId = personId;
        this.createdAt = now;
    }

    public UUID getPersonId() { return personId; }
}
