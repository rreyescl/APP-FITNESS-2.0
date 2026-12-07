package com.appfitness.identity;

import com.appfitness.audit.AuditService;
import com.appfitness.audit.AuditService.Outcome;
import com.appfitness.common.ApiException;
import com.appfitness.security.SessionRevoker;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifica el correo (acción explícita por POST) y activa la cuenta y el perfil de profesor (CA-01).
 * Enlace original (R-03, decisión aprobada el 2026-12-06): exige la contraseña con la que se inició el registro. Quien
 * no la conoce (por ejemplo, el titular de un correo que otra persona registró) no puede activar la cuenta; puede
 * registrarse de nuevo y recibir un enlace reanudado para elegir su propia contraseña (D-034). Los intentos fallidos se
 * cuentan en el propio enlace y, al llegar al máximo, el enlace se invalida.
 * Si el enlace es de una cuenta reanudada (D-034), la verificación exige y aplica una contraseña nueva en la misma
 * transacción: la cuenta solo queda activa si ambos pasos se completan, y la contraseña anterior deja de servir.
 */
@Service
public class VerificationService {
    private final TokenService tokens;
    private final PersonRepository people;
    private final CredentialRepository credentials;
    private final TeacherProfileRepository teachers;
    private final PasswordPolicy policy;
    private final PasswordEncoder encoder;
    private final SessionRevoker sessions;
    private final AuditService audit;
    private final Clock clock;
    private final com.appfitness.common.AppProperties props;
    private final org.springframework.transaction.support.TransactionTemplate tx;
    private final String dummyHash;

    public VerificationService(TokenService tokens, PersonRepository people, CredentialRepository credentials,
                               TeacherProfileRepository teachers, PasswordPolicy policy, PasswordEncoder encoder,
                               SessionRevoker sessions, AuditService audit, Clock clock, com.appfitness.common.AppProperties props,
                               org.springframework.transaction.support.TransactionTemplate tx) {
        this.props = props;
        this.tx = tx;
        this.dummyHash = encoder.encode("dummy-password-for-timing-equalization");
        this.tokens = tokens;
        this.people = people;
        this.credentials = credentials;
        this.teachers = teachers;
        this.policy = policy;
        this.encoder = encoder;
        this.sessions = sessions;
        this.audit = audit;
        this.clock = clock;
    }

    /** Dice al frontend si el enlace exige contraseña nueva. No consume el token. */
    @Transactional(readOnly = true)
    public boolean requiresNewPassword(String token) {
        return tokens.peek(token, TokenService.Purpose.EMAIL_VERIFICATION)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid"))
                .requiresNewPassword();
    }

    /**
     * Sin transacción exterior: la comprobación de la contraseña (lenta, Argon2id) no retiene una conexión, y el intento
     * fallido se guarda en su propia transacción. La activación ocurre en una sola transacción ({@link #complete}).
     */
    public void verify(String token, String password, String newPassword) {
        TokenService.TokenInfo info = tokens.peek(token, TokenService.Purpose.EMAIL_VERIFICATION)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid"));
        if (!info.requiresNewPassword()) {
            // Enlace original: hay que demostrar que se conoce la contraseña del registro. Se comprueba antes de
            // consumir el enlace; un error no lo gasta, pero cuenta como intento fallido.
            if (password == null || password.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "password_required");
            String stored = credentials.findById(info.personId()).map(Credential::getPasswordHash).orElse(dummyHash);
            boolean matches = encoder.matches(password, stored) && !stored.equals(dummyHash);
            if (!matches) {
                tokens.recordFailedAttempt(token, TokenService.Purpose.EMAIL_VERIFICATION, props.tokens().verificationMaxAttempts());
                throw new ApiException(HttpStatus.BAD_REQUEST, "verification_password_invalid");
            }
        }
        String computed = null;
        if (info.requiresNewPassword()) {
            // Se valida antes de consumir: una contraseña inválida no gasta el enlace.
            if (newPassword == null || newPassword.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "new_password_required");
            }
            policy.violation(newPassword).ifPresent(code -> { throw new ApiException(HttpStatus.BAD_REQUEST, code); });
            computed = encoder.encode(newPassword);
        }
        final String newHash = computed;
        tx.executeWithoutResult(status -> complete(token, newHash));
    }

    private void complete(String token, String newHash) {
        TokenService.TokenInfo used = tokens.consume(token, TokenService.Purpose.EMAIL_VERIFICATION)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid"));
        UUID personId = used.personId();
        Instant now = Instant.now(clock);
        Person person = people.findById(personId).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "token_invalid"));
        if (used.requiresNewPassword()) {
            if (newHash == null) throw new ApiException(HttpStatus.BAD_REQUEST, "new_password_required"); // no ocurre: mismo token
            credentials.findById(personId).ifPresentOrElse(
                    c -> c.replaceHash(newHash, now),
                    () -> credentials.save(new Credential(personId, newHash, now)));
            sessions.revokeAll(personId);
            audit.record(personId, "ACCOUNT", "PASSWORD_SET_ON_VERIFICATION", "person", personId.toString(), Outcome.SUCCESS);
        }
        if (!person.isActive()) {
            person.activate(now);
            audit.record(personId, "ACCOUNT", "EMAIL_VERIFIED", "person", personId.toString(), Outcome.SUCCESS);
        }
        if (!teachers.existsById(personId)) {
            teachers.save(new TeacherProfile(personId, now));
            audit.record(personId, "TEACHER", "TEACHER_PROFILE_ACTIVATED", "teacher_profile", personId.toString(), Outcome.SUCCESS);
        }
    }
}
