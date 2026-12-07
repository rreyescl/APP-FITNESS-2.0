package com.appfitness.relations;

import com.appfitness.security.PersonPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contexto de profesor. El filtro de contexto ya comprobó el perfil, pero cada operación vuelve a filtrar por la
 * identidad autenticada: el identificador de la ruta nunca decide a quién pertenece un recurso.
 */
@RestController
@RequestMapping("/api/v1/teacher")
class TeacherController {
    record InviteRequest(@NotBlank @Size(max = 254) String email) {}

    private final InvitationService invitations;
    private final LinkService links;

    TeacherController(InvitationService invitations, LinkService links) {
        this.invitations = invitations;
        this.links = links;
    }

    @PostMapping("/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    InvitationService.InvitationView invite(@AuthenticationPrincipal PersonPrincipal me, @Valid @RequestBody InviteRequest r) {
        return invitations.invite(me.personId(), r.email());
    }

    @GetMapping("/invitations")
    List<InvitationService.InvitationView> invitations(@AuthenticationPrincipal PersonPrincipal me,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "50") int size) {
        return invitations.list(me.personId(), page, size);
    }

    @PostMapping("/invitations/{id}/cancellation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID id) {
        invitations.cancel(me.personId(), id);
    }

    @GetMapping("/students")
    List<LinkService.StudentView> students(@AuthenticationPrincipal PersonPrincipal me) {
        return links.students(me.personId());
    }

    @GetMapping("/students/{linkId}")
    LinkService.StudentView student(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId) {
        return links.student(me.personId(), linkId);
    }

    @PostMapping("/students/{linkId}/termination")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void end(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId) {
        links.endAsTeacher(me.personId(), linkId);
    }
}
