package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.mail.MailRequested;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Registro. La respuesta es la misma exista o no la cuenta (CA-02). Se calcula siempre el hash de la contraseña
 * para igualar el tiempo; el correo se envía de forma asíncrona.
 */
@Service
public class RegistrationService {
    private final PersonRepository people;
    private final CredentialRepository credentials;
    private final TokenService tokens;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final JdbcClient jdbc;
    private final PersonDirectory directory;
    private final Clock clock;
    private final AppProperties props;

    public RegistrationService(PersonRepository people, CredentialRepository credentials, TokenService tokens,
                               PasswordEncoder encoder, PasswordPolicy policy, AuditService audit,
                               ApplicationEventPublisher events, JdbcClient jdbc, PersonDirectory directory, Clock clock, AppProperties props) {
        this.directory = directory;
        this.people = people;
        this.credentials = credentials;
        this.tokens = tokens;
        this.encoder = encoder;
        this.policy = policy;
        this.audit = audit;
        this.events = events;
        this.jdbc = jdbc;
        this.clock = clock;
        this.props = props;
    }

    /** Datos ya validados y con la contraseña ya cifrada: no dependen de si la cuenta existe. */
    public record Prepared(String email, String name, String hash) {}

    /**
     * Parte síncrona del registro: valida y cifra la contraseña. Tarda lo mismo exista o no la cuenta. El resto
     * ({@link #complete}) se hace en segundo plano después de responder (ADR-T10: tiempo aproximado igual).
     */
    public Prepared prepare(String rawEmail, String displayName, String password) {
        String email = EmailNormalizer.normalize(rawEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "email_invalid"));
        policy.violation(password).ifPresent(code -> { throw new ApiException(HttpStatus.BAD_REQUEST, code); });
        return new Prepared(email, displayName.strip(), encoder.encode(password));
    }

    @Transactional
    public void complete(Prepared prepared) {
        String email = prepared.email();
        String hash = prepared.hash();
        String name = prepared.name();
        Instant now = Instant.now(clock);

        Optional<Person> existing = people.findByEmailNormalized(email);
        if (existing.isEmpty()) {
            Person p = people.saveAndFlush(new Person(UUID.randomUUID(), email, name, now));
            credentials.save(new Credential(p.getId(), hash, now));
            directory.recordTerms(p.getId(), props.termsVersion());
            sendVerification(p, email, false);
            audit.record(p.getId(), "ACCOUNT", "ACCOUNT_REGISTERED", "person", p.getId().toString(), Outcome.SUCCESS);
        } else if (!existing.get().isActive() && resumePending(existing.get(), email)) {
            // Cuenta pendiente: nunca se tocan su contraseña ni sus datos (R-03). Solo se reanuda la verificación.
        } else {
            Person p = existing.get();
            events.publishEvent(new MailRequested(MailRequested.Kind.ACCOUNT_ALREADY_EXISTS, email, p.getDisplayName(), null));
            audit.record(p.getId(), "ACCOUNT", "ACCOUNT_REGISTRATION_EXISTING", "person", p.getId().toString(), Outcome.FAILURE);
        }
    }

    /**
     * Cuenta sin verificar: no cambia credenciales ni datos. Si el intervalo mínimo y el límite diario lo permiten,
     * emite un enlace nuevo (el anterior queda invalidado) y lo envía al correo de la cuenta. Si no, no hace nada
     * visible. La respuesta HTTP es la misma en todos los casos.
     *
     * @return false si, tras tomar el bloqueo, la cuenta resultó estar ya verificada (carrera con la verificación).
     */
    private boolean resumePending(Person p, String email) {
        tokens.lockPerson(p.getId());
        String status = jdbc.sql("SELECT status FROM person WHERE id = :id").param("id", p.getId()).query(String.class).single();
        if (Person.ACTIVE.equals(status)) return false;
        if (tokens.mayReissue(p.getId(), TokenService.Purpose.EMAIL_VERIFICATION,
                props.tokens().resendCooldown(), props.tokens().resendDailyLimit())) {
            // Enlace reanudado: exige fijar una contraseña nueva (cierra R-03, D-034).
            sendVerification(p, email, true);
            audit.record(p.getId(), "ACCOUNT", "ACCOUNT_VERIFICATION_RESENT", "person", p.getId().toString(), Outcome.SUCCESS);
        }
        return true;
    }

    private void sendVerification(Person p, String email, boolean resumed) {
        String token = tokens.issue(p.getId(), TokenService.Purpose.EMAIL_VERIFICATION,
                props.tokens().emailVerificationTtl(), resumed);
        // El token va en el fragmento (#) para que no llegue a registros de servidor ni a cabeceras Referer.
        String link = UriComponentsBuilder.fromUriString(props.publicBaseUrl()).path("/verify-email")
                .fragment("token=" + token + (resumed ? "&resume=1" : "")).build().toUriString();
        events.publishEvent(new MailRequested(
                resumed ? MailRequested.Kind.EMAIL_VERIFICATION_RESUMED : MailRequested.Kind.EMAIL_VERIFICATION,
                email, p.getDisplayName(), link));
    }
}
