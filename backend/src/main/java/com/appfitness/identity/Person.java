package com.appfitness.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Entidad interna del módulo Identidad. No se expone en la API (ADR-T03). */
@Entity
@Table(name = "person")
public class Person {
    public static final String PENDING = "PENDING";
    public static final String ACTIVE = "ACTIVE";

    @Id
    private UUID id;
    @Column(name = "email_normalized", nullable = false)
    private String emailNormalized;
    @Column(name = "display_name", nullable = false)
    private String displayName;
    @Column(nullable = false)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "verified_at")
    private Instant verifiedAt;

    protected Person() {}

    public Person(UUID id, String emailNormalized, String displayName, Instant now) {
        this.id = id;
        this.emailNormalized = emailNormalized;
        this.displayName = displayName;
        this.status = PENDING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public String getEmailNormalized() { return emailNormalized; }
    public String getDisplayName() { return displayName; }
    public String getStatus() { return status; }
    public boolean isActive() { return ACTIVE.equals(status); }

    public void rename(String name, Instant now) {
        this.displayName = name;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        this.status = ACTIVE;
        this.verifiedAt = now;
        this.updatedAt = now;
    }
}
