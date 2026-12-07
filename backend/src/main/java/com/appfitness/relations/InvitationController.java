package com.appfitness.relations;

import com.appfitness.identity.InvitedRegistrationService;
import com.appfitness.identity.PersonDirectory;
import com.appfitness.security.PersonPrincipal;
import com.appfitness.security.SessionEstablisher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lado del invitado. Las consultas y el rechazo trabajan solo con el enlace (POST, nunca GET con efectos).
 * La aceptación exige sesión de la cuenta cuyo correo coincide.
 */
@RestController
@RequestMapping("/api/v1/invitations")
class InvitationController {
    record TokenRequest(@NotBlank @Size(max = 64) String token) {}

    record InvitedRegistration(@NotBlank @Size(max = 64) String token, @NotBlank @Size(max = 80) String displayName,
                               @NotBlank @Size(max = 256) String password, @AssertTrue boolean acceptTerms) {}

    private final InvitationService invitations;
    private final InvitedRegistrationService registration;
    private final SessionEstablisher sessions;
    private final PersonDirectory directory;

    InvitationController(InvitationService invitations, InvitedRegistrationService registration,
                         SessionEstablisher sessions, PersonDirectory directory) {
        this.invitations = invitations;
        this.registration = registration;
        this.sessions = sessions;
        this.directory = directory;
    }

    @PostMapping("/lookups")
    InvitationService.PublicInvitation lookup(@Valid @RequestBody TokenRequest r) {
        return invitations.actionable(r.token());
    }

    @PostMapping("/declinations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decline(@Valid @RequestBody TokenRequest r) {
        invitations.decline(r.token());
    }

    /** Alta desde el enlace: cuenta verificada con el correo fijado y sesión iniciada. No acepta la invitación. */
    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> register(@Valid @RequestBody InvitedRegistration r, HttpServletRequest req, HttpServletResponse res) {
        InvitedRegistrationService.Registered reg;
        try {
            reg = registration.register(r.token(), r.displayName(), r.password());
        } catch (org.springframework.dao.DataIntegrityViolationException race) {
            throw new com.appfitness.common.ApiException(HttpStatus.CONFLICT, "account_exists");
        }
        UUID id = reg.personId();
        sessions.establish(req, res, id, reg.credentialStamp());
        return Map.of("personId", id, "profiles", directory.profiles(id));
    }

    @PostMapping("/acceptances")
    InvitationService.Acceptance accept(@AuthenticationPrincipal PersonPrincipal me, @Valid @RequestBody TokenRequest r) {
        return invitations.accept(me.personId(), r.token());
    }
}
