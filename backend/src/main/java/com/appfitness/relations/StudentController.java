package com.appfitness.relations;

import com.appfitness.security.PersonPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Contexto de alumno. Solo las vinculaciones de la persona autenticada como alumno. */
@RestController
@RequestMapping("/api/v1/student")
class StudentController {
    private final LinkService links;

    StudentController(LinkService links) {
        this.links = links;
    }

    @GetMapping("/teachers")
    List<LinkService.TeacherView> teachers(@AuthenticationPrincipal PersonPrincipal me) {
        return links.teachers(me.personId());
    }

    @PostMapping("/teachers/{linkId}/termination")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void end(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId) {
        links.endAsStudent(me.personId(), linkId);
    }
}
