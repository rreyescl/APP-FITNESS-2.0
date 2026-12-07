package com.appfitness.places;

import com.appfitness.places.PlaceModel.*;
import com.appfitness.security.PersonPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Catálogo central de equipamiento (P-01). Contenido de plataforma, sin datos personales; requiere sesión. */
@RestController
@RequestMapping("/api/v1/equipment-catalog")
class EquipmentCatalogController {
    private final PlaceService places;

    EquipmentCatalogController(PlaceService places) {
        this.places = places;
    }

    @GetMapping
    List<EquipmentCategoryView> equipmentCatalog() {
        return places.catalog();
    }
}

/** Contexto de alumno: sus lugares e inventarios. Cada operación se filtra por la persona autenticada. */
@RestController
@RequestMapping("/api/v1/student/places")
class StudentPlaceController {
    private final PlaceService places;

    StudentPlaceController(PlaceService places) {
        this.places = places;
    }

    @GetMapping
    List<PlaceView> listPlaces(@AuthenticationPrincipal PersonPrincipal me, @RequestParam(defaultValue = "false") boolean includeArchived) {
        return places.list(me.personId(), includeArchived);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlaceView createPlace(@AuthenticationPrincipal PersonPrincipal me, @Valid @RequestBody PlaceRequest r) {
        return places.create(me.personId(), r);
    }

    @GetMapping("/{placeId}")
    PlaceView getPlace(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID placeId) {
        return places.get(me.personId(), placeId);
    }

    @PutMapping("/{placeId}")
    PlaceView updatePlace(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID placeId, @Valid @RequestBody PlaceUpdate r) {
        return places.update(me.personId(), placeId, r.version(), r.content());
    }

    @PostMapping("/{placeId}/archive")
    PlaceView archivePlace(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID placeId) {
        return places.archive(me.personId(), placeId);
    }
}

/** Contexto de profesor: consulta de solo lectura (P-02) de los lugares activos de un alumno con vinculación vigente. */
@RestController
@RequestMapping("/api/v1/teacher")
class TeacherPlaceController {
    private final PlaceService places;

    TeacherPlaceController(PlaceService places) {
        this.places = places;
    }

    @GetMapping("/students/{linkId}/places")
    List<TeacherPlaceView> studentPlaces(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId) {
        return places.forTeacher(me.personId(), linkId);
    }
}
