package com.appfitness.identity;

import com.appfitness.common.ApiException;
import com.appfitness.security.PersonPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
    record RegistrationRequest(
            @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 80) String displayName,
            @NotBlank @Size(max = 256) String password,
            @AssertTrue boolean acceptTerms) {}

    record VerificationRequest(@NotBlank @Size(max = 64) String token, @Size(max = 256) String password, @Size(max = 256) String newPassword) {}

    record TokenLookup(@NotBlank @Size(max = 64) String token) {}

    record RecoveryRequest(@NotBlank @Size(max = 254) String email) {}

    record RecoveryConfirmation(@NotBlank @Size(max = 64) String token, @NotBlank @Size(max = 256) String newPassword) {}

    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 256) String password) {}

    private final RegistrationService registration;
    private final VerificationService verification;
    private final AuthenticationService authentication;
    private final PasswordRecoveryService recovery;
    private final RecoveryDispatcher recoveryDispatcher;
    private final RegistrationDispatcher registrationDispatcher;
    private final com.appfitness.security.SessionEstablisher sessionEstablisher;

    AuthController(RegistrationService registration, VerificationService verification,
                   AuthenticationService authentication, PasswordRecoveryService recovery, RecoveryDispatcher recoveryDispatcher,
                   RegistrationDispatcher registrationDispatcher,
                   com.appfitness.security.SessionEstablisher sessionEstablisher) {
        this.recovery = recovery;
        this.recoveryDispatcher = recoveryDispatcher;
        this.registrationDispatcher = registrationDispatcher;
        this.registration = registration;
        this.verification = verification;
        this.authentication = authentication;
        this.sessionEstablisher = sessionEstablisher;
    }

    /** Solo existe para que el cliente reciba la cookie XSRF-TOKEN antes de su primera operación. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {}

    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, String> register(@Valid @RequestBody RegistrationRequest r) {
        registrationDispatcher.complete(registration.prepare(r.email(), r.displayName(), r.password()));
        return Map.of("status", "ACCEPTED");
    }

    @PostMapping("/email-verifications")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verify(@Valid @RequestBody VerificationRequest r) {
        verification.verify(r.token(), r.password(), r.newPassword());
    }

    /** No consume el token. Solo dice si el enlace exige fijar una contraseña nueva (cuenta reanudada). */
    @PostMapping("/email-verifications/lookups")
    Map<String, Boolean> lookup(@Valid @RequestBody TokenLookup r) {
        return Map.of("requiresNewPassword", verification.requiresNewPassword(r.token()));
    }

    /** Respuesta uniforme exista o no la cuenta. */
    @PostMapping("/password-recoveries")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, String> requestRecovery(@Valid @RequestBody RecoveryRequest r) {
        recoveryDispatcher.request(r.email());
        return Map.of("status", "ACCEPTED");
    }

    @PostMapping("/password-recoveries/confirmations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmRecovery(@Valid @RequestBody RecoveryConfirmation r) {
        recovery.confirm(r.token(), r.newPassword());
    }

    @PostMapping("/sessions")
    Map<String, Object> login(@Valid @RequestBody LoginRequest r, HttpServletRequest req, HttpServletResponse res) {
        AuthenticationService.AuthenticatedPerson who = authentication.authenticate(r.email(), r.password(), req.getRemoteAddr());
        sessionEstablisher.establish(req, res, who.personId(), who.credentialStamp());
        return Map.of("personId", who.personId(), "displayName", who.displayName(),
                "profiles", who.profiles());
    }

    @DeleteMapping("/sessions/current")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest req, Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof PersonPrincipal p) {
            authentication.recordLogout(p.personId());
        }
        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }
}
