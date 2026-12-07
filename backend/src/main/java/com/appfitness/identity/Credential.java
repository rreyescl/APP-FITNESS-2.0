package com.appfitness.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credential")
public class Credential {
    @Id
    @Column(name = "person_id")
    private UUID personId;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;
    @Column(nullable = false)
    private long generation;

    protected Credential() {}

    public Credential(UUID personId, String passwordHash, Instant now) {
        this.personId = personId;
        this.passwordHash = passwordHash;
        this.changedAt = now;
    }

    public UUID getPersonId() { return personId; }
    public String getPasswordHash() { return passwordHash; }

    public Instant getChangedAt() { return changedAt; }
    public long getGeneration() { return generation; }

    /** Recifrado con otro algoritmo o parámetros: misma contraseña, por eso no cambia la fecha de cambio. */
    public void rehash(String hash) {
        this.passwordHash = hash;
    }

    public void replaceHash(String hash, Instant now) {
        this.passwordHash = hash;
        this.changedAt = now;
        this.generation++;
    }
}
