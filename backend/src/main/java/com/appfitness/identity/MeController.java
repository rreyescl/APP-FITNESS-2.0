package com.appfitness.identity;

import com.appfitness.common.ApiException;
import com.appfitness.security.PersonPrincipal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Recursos de la identidad de quien tiene la sesión. Solo devuelve los datos de esa persona. */
@RestController
@RequestMapping("/api/v1/me")
class MeController {
    private final PersonRepository people;
    private final PersonDirectory directory;
    private final ProfileService profileService;

    MeController(PersonRepository people, PersonDirectory directory, ProfileService profileService) {
        this.people = people;
        this.directory = directory;
        this.profileService = profileService;
    }

    @GetMapping
    Map<String, Object> me(Authentication auth) {
        if (!(auth.getPrincipal() instanceof PersonPrincipal p)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthenticated");
        }
        Person person = people.findById(p.personId())
                .filter(Person::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "unauthenticated"));
        return Map.of("personId", person.getId(), "displayName", person.getDisplayName(), "profiles", directory.profiles(person.getId()));
    }

    record TeacherProfileRequest(@jakarta.validation.constraints.AssertTrue boolean acceptTerms) {}

    /** Activación explícita del perfil de profesor (CA-07). Registra la aceptación de condiciones con su versión (CA-15). Idempotente. */
    @org.springframework.web.bind.annotation.PostMapping("/teacher-profile")
    Map<String, Object> activateTeacher(Authentication auth, @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody TeacherProfileRequest r) {
        if (!(auth.getPrincipal() instanceof PersonPrincipal p)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthenticated");
        }
        profileService.activateTeacher(p.personId());
        return Map.of("profiles", directory.profiles(p.personId()));
    }
}
