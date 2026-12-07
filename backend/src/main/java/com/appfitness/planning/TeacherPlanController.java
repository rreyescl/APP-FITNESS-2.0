package com.appfitness.planning;

import com.appfitness.planning.PlanModel.*;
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

/** Contexto de profesor: planificaciones y catálogo. Cada operación se filtra por el profesor autenticado. */
@RestController
@RequestMapping("/api/v1/teacher")
class TeacherPlanController {
    private final PlanService plans;
    private final CatalogService catalog;

    TeacherPlanController(PlanService plans, CatalogService catalog) {
        this.plans = plans;
        this.catalog = catalog;
    }

    @GetMapping("/overview")
    TeacherOverview overview(@AuthenticationPrincipal PersonPrincipal me) {
        return plans.overview(me.personId());
    }

    @GetMapping("/plans")
    List<PlanSummary> all(@AuthenticationPrincipal PersonPrincipal me) {
        return plans.list(me.personId(), null);
    }

    @GetMapping("/students/{linkId}/plans")
    List<PlanSummary> forStudent(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId) {
        return plans.listForLink(me.personId(), linkId);
    }

    @PostMapping("/students/{linkId}/plans")
    @ResponseStatus(HttpStatus.CREATED)
    PlanDetail create(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID linkId, @Valid @RequestBody PlanContent content) {
        return plans.create(me.personId(), linkId, content);
    }

    @GetMapping("/plans/{planId}")
    PlanDetail detail(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID planId) {
        return plans.detail(me.personId(), planId);
    }

    @PutMapping("/plans/{planId}/draft")
    PlanDetail save(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID planId, @Valid @RequestBody SaveRequest r) {
        return plans.save(me.personId(), planId, r.baseVersion(), r.content());
    }

    @PostMapping("/plans/{planId}/publication")
    PlanDetail publish(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID planId, @Valid @RequestBody PublishRequest r) {
        return plans.publish(me.personId(), planId, r.version(), r.acknowledgeWarnings());
    }

    @GetMapping("/plans/{planId}/versions/{version}")
    VersionView version(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID planId, @PathVariable int version) {
        return plans.versionView(me.personId(), planId, version);
    }

    @GetMapping("/exercises")
    List<ExerciseView> exercises(@RequestParam(required = false) String query) {
        return catalog.exercises(query);
    }

    @GetMapping("/prescription-parameters")
    List<ParameterView> parameters() {
        return catalog.parameters();
    }
}
