package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.relations.InvitationService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Alta de una persona sin cuenta desde el enlace de invitación (ADR-T10, opción A). El enlace demuestra el control
 * del correo, que queda fijado. Si ya existe una cuenta con ese correo (verificada o PENDIENTE) no se crea ni se
 * modifica nada: una invitación nunca sustituye credenciales ni verifica una cuenta pendiente (D-034).
 * No crea perfil: el de alumno nace al aceptar la invitación.
 */
@Service
public class InvitedRegistrationService {
    private final InvitationService invitations;
    private final PersonRepository people;
    private final CredentialRepository credentials;
    private final PersonDirectory directory;
    private final PasswordPolicy policy;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final AppProperties props;
    private final Clock clock;

    InvitedRegistrationService(InvitationService invitations, PersonRepository people, CredentialRepository credentials,
                               PersonDirectory directory, PasswordPolicy policy, PasswordEncoder encoder,
                               AuditService audit, AppProperties props, Clock clock) {
        this.invitations = invitations;
        this.people = people;
        this.credentials = credentials;
        this.directory = directory;
        this.policy = policy;
        this.encoder = encoder;
        this.audit = audit;
        this.props = props;
        this.clock = clock;
    }

    public record Registered(UUID personId, long credentialStamp) {}

    @Transactional
    public Registered register(String token, String displayName, String password) {
        InvitationService.PublicInvitation inv = invitations.actionable(token);
        policy.violation(password).ifPresent(code -> { throw new ApiException(HttpStatus.BAD_REQUEST, code); });
        String hash = encoder.encode(password);
        if (directory.byEmail(inv.invitedEmail()).isPresent()) {
            // Cuenta existente (activa o pendiente): sin cambios. Quien tiene el enlace controla el buzón, no el profesor.
            throw new ApiException(HttpStatus.CONFLICT, "account_exists");
        }
        Instant now = Instant.now(clock);
        Person p = new Person(UUID.randomUUID(), inv.invitedEmail(), displayName.strip(), now);
        p.activate(now); // el enlace demostró el control del correo
        p = people.saveAndFlush(p);
        credentials.save(new Credential(p.getId(), hash, now));
        directory.recordTerms(p.getId(), props.termsVersion());
        audit.record(p.getId(), "ACCOUNT", "INVITED_ACCOUNT_REGISTERED", "person", p.getId().toString(), Outcome.SUCCESS);
        return new Registered(p.getId(), 0L);
    }
}
