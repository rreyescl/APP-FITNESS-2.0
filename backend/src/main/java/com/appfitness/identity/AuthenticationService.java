package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Autenticación por correo y contraseña. Respuesta uniforme para cuenta inexistente, sin verificar o contraseña
 * errónea (CA-02). Se calcula el hash también para cuentas inexistentes. Retardo progresivo (CA-04).
 */
@Service
public class AuthenticationService {
    private final PersonRepository people;
    private final CredentialRepository credentials;
    private final PersonDirectory directory;
    private final PasswordEncoder encoder;
    private final LoginThrottle throttle;
    private final AuditService audit;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final String dummyHash;

    public AuthenticationService(PersonRepository people, CredentialRepository credentials, PersonDirectory directory,
                                 PasswordEncoder encoder, LoginThrottle throttle, AuditService audit,
                                 TransactionTemplate tx, Clock clock) {
        this.people = people;
        this.credentials = credentials;
        this.directory = directory;
        this.encoder = encoder;
        this.throttle = throttle;
        this.audit = audit;
        this.tx = tx;
        this.clock = clock;
        this.dummyHash = encoder.encode("dummy-password-for-timing-equalization");
    }

    public record AuthenticatedPerson(UUID personId, String displayName, java.util.List<String> profiles, long credentialStamp) {}

    public AuthenticatedPerson authenticate(String rawEmail, String password, String origin) {
        String email = EmailNormalizer.normalize(rawEmail).orElse("invalid:" + (rawEmail == null ? "" : rawEmail.strip()));
        String accountKey = LoginThrottle.accountKey(email);
        String originKey = LoginThrottle.originKey(origin);

        Optional<Long> wait = throttle.retryAfter(accountKey, originKey);
        if (wait.isPresent()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts", wait.get());
        }

        Optional<Person> person = people.findByEmailNormalized(email);
        Optional<Credential> credential = person.flatMap(p -> credentials.findById(p.getId()));
        String hash = credential.map(Credential::getPasswordHash).orElse(dummyHash);
        boolean matches = encoder.matches(password == null ? "" : password, hash);

        if (person.isEmpty() || credential.isEmpty() || !person.get().isActive() || !matches) {
            throttle.recordFailure(accountKey, originKey);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials");
        }

        Person p = person.get();
        // La marca es la de la credencial que se comprobó: si otra operación la cambia después, la sesión no servirá.
        long stamp = credential.get().getGeneration();
        return tx.execute(status -> {
            Instant now = Instant.now(clock);
            credentials.findById(p.getId()).ifPresent(c -> {
                if (encoder.upgradeEncoding(c.getPasswordHash()) && c.getGeneration() == stamp) {
                    c.rehash(encoder.encode(password));
                }
            });
            audit.record(p.getId(), "ACCOUNT", "LOGIN", "session", null, Outcome.SUCCESS);
            throttle.reset(accountKey);
            return new AuthenticatedPerson(p.getId(), p.getDisplayName(), directory.profiles(p.getId()), stamp);
        });
    }

    public void recordLogout(UUID personId) {
        tx.executeWithoutResult(s -> audit.record(personId, "ACCOUNT", "LOGOUT", "session", null, Outcome.SUCCESS));
    }
}
