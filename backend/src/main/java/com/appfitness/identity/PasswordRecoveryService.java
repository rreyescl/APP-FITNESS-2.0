package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.common.AppProperties;
import com.appfitness.mail.MailRequested;
import com.appfitness.security.SessionRevoker;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Recuperación de contraseña (CA-02, CA-03, CA-05). La solicitud no revela si la cuenta existe. El enlace es de un
 * solo uso, vence (1 h provisional), se guarda como huella y revoca los anteriores. Al confirmar se cambia la
 * contraseña y se cierran todas las sesiones de la persona.
 */
@Service
public class PasswordRecoveryService {
    private final PersonRepository people;
    private final CredentialRepository credentials;
    private final TokenService tokens;
    private final PasswordPolicy policy;
    private final PasswordEncoder encoder;
    private final SessionRevoker sessions;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final AppProperties props;

    public PasswordRecoveryService(PersonRepository people, CredentialRepository credentials, TokenService tokens,
                                   PasswordPolicy policy, PasswordEncoder encoder, SessionRevoker sessions,
                                   AuditService audit, ApplicationEventPublisher events, Clock clock, AppProperties props) {
        this.people = people;
        this.credentials = credentials;
        this.tokens = tokens;
        this.policy = policy;
        this.encoder = encoder;
        this.sessions = sessions;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
        this.props = props;
    }

    /** Siempre termina igual hacia fuera. Solo una cuenta verificada, dentro del intervalo y del límite diario, recibe un enlace. */
    @Transactional
    public void request(String rawEmail) {
        Optional<String> email = EmailNormalizer.normalize(rawEmail);
        Optional<Person> person = email.flatMap(people::findByEmailNormalized).filter(Person::isActive);
        if (person.isEmpty()) return;
        Person p = person.get();
        tokens.lockPerson(p.getId());
        if (!tokens.mayReissue(p.getId(), TokenService.Purpose.PASSWORD_RECOVERY,
                props.tokens().resendCooldown(), props.tokens().resendDailyLimit())) {
            return;
        }
        String token = tokens.issue(p.getId(), TokenService.Purpose.PASSWORD_RECOVERY, props.tokens().passwordRecoveryTtl());
        // En el fragmento (#): no llega a registros de servidor ni a cabeceras Referer.
        String link = UriComponentsBuilder.fromUriString(props.publicBaseUrl()).path("/reset-password")
                .fragment("token=" + token).build().toUriString();
        events.publishEvent(new MailRequested(MailRequested.Kind.PASSWORD_RECOVERY, p.getEmailNormalized(), p.getDisplayName(), link));
        audit.record(p.getId(), "ACCOUNT", "PASSWORD_RECOVERY_REQUESTED", "person", p.getId().toString(), Outcome.SUCCESS);
    }

    @Transactional
    public void confirm(String token, String newPassword) {
        // La contraseña se valida antes de consumir: una contraseña inválida no gasta el enlace.
        policy.violation(newPassword).ifPresent(code -> { throw new ApiException(HttpStatus.BAD_REQUEST, code); });
        String hash = encoder.encode(newPassword);
        UUID personId = tokens.consume(token, TokenService.Purpose.PASSWORD_RECOVERY)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid")).personId();
        Person person = people.findById(personId).filter(Person::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid"));
        Instant now = Instant.now(clock);
        credentials.findById(personId).ifPresentOrElse(
                c -> c.replaceHash(hash, now),
                () -> credentials.save(new Credential(personId, hash, now)));
        tokens.revokeAll(personId, TokenService.Purpose.PASSWORD_RECOVERY);
        sessions.revokeAll(personId);
        audit.record(personId, "ACCOUNT", "PASSWORD_RECOVERED", "person", person.getId().toString(), Outcome.SUCCESS);
    }
}
