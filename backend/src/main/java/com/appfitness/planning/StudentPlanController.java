package com.appfitness.planning;

import com.appfitness.planning.PlanModel.StudentPlanSummary;
import com.appfitness.planning.PlanModel.StudentPlanView;
import com.appfitness.security.PersonPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Contexto de alumno: planificaciones publicadas y visibles para la persona autenticada. */
@RestController
@RequestMapping("/api/v1/student/plans")
class StudentPlanController {
    private final StudentPlanService plans;

    StudentPlanController(StudentPlanService plans) {
        this.plans = plans;
    }

    @GetMapping
    List<StudentPlanSummary> list(@AuthenticationPrincipal PersonPrincipal me) {
        return plans.list(me.personId());
    }

    @GetMapping("/{planId}")
    StudentPlanView view(@AuthenticationPrincipal PersonPrincipal me, @PathVariable UUID planId) {
        return plans.view(me.personId(), planId);
    }
}
