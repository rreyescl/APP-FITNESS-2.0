package com.appfitness.planning;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Modelo del contrato de planificaciones. Estructura de D-004 (bloque → semana → sesión → ejercicio), prescripción
 * flexible con parámetros del catálogo central (D-007). Son objetos de transferencia: nunca entidades.
 */
public final class PlanModel {
    private PlanModel() {}

    // ------------------------------------------------------------------ entrada (lo que envía el profesor)

    public record PlanContent(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 2000) String description,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull @Size(min = 1, max = 12) List<@Valid @NotNull Block> blocks) {}

    public record Block(@Size(max = 80) String name, @NotNull @Size(min = 1, max = 16) List<@Valid @NotNull Week> weeks) {}

    public record Week(@NotNull @Size(max = 14) List<@Valid @NotNull Session> sessions) {}

    public record Session(@NotBlank @Size(max = 80) String label, @NotNull @Size(max = 40) List<@Valid @NotNull PlannedExercise> exercises) {}

    public record PlannedExercise(@NotNull UUID exerciseId, @NotNull Map<String, BigDecimal> prescription, @Size(max = 500) String notes) {}

    // ------------------------------------------------------------------ fotografía integral de una versión (D-023)

    /**
     * Formato de la fotografía guardada en JSONB. 1: nombre y tipo del ejercicio. 2: añade la URL del tutorial. Se
     * conserva tal como estaba al guardar: cambiar el catálogo después no altera versiones guardadas (D-023).
     */
    public static final int SNAPSHOT_FORMAT = 2;

    public record Snapshot(String name, String description, LocalDate startDate, LocalDate endDate, List<SnapshotBlock> blocks) {}

    public record SnapshotBlock(int order, String name, List<SnapshotWeek> weeks) {}

    public record SnapshotWeek(int number, List<SnapshotSession> sessions) {}

    public record SnapshotSession(int order, String label, List<SnapshotExercise> exercises) {}

    public record SnapshotExercise(int order, UUID exerciseId, String exerciseName, String exerciseKind,
                                   Map<String, BigDecimal> prescription, String notes, String tutorialUrl) {}

    // ------------------------------------------------------------------ salida

    public enum PlanStatus { DRAFT, PUBLISHED, PUBLISHED_WITH_CHANGES }

    public record PlanSummary(UUID id, UUID linkId, String studentDisplayName, String name, LocalDate startDate, LocalDate endDate,
                              int latestVersion, Integer publishedVersion, PlanStatus status, Instant updatedAt) {}

    public record VersionSummary(int version, String name, LocalDate startDate, LocalDate endDate, Instant createdAt, Instant publishedAt) {}

    public record PlanDetail(UUID id, UUID linkId, String studentDisplayName, int latestVersion, Integer publishedVersion,
                             PlanStatus status, Snapshot content, List<VersionSummary> versions, List<String> warnings) {}

    public record VersionView(int version, Instant createdAt, Instant publishedAt, Snapshot content) {}

    public record PublishRequest(@NotNull Integer version, boolean acknowledgeWarnings) {}

    public record SaveRequest(@NotNull Integer baseVersion, @NotNull @Valid PlanContent content) {}

    public record StudentPlanSummary(UUID id, String name, String description, LocalDate startDate, LocalDate endDate,
                                     String teacherDisplayName, int version) {}

    public record StudentPlanView(UUID id, String teacherDisplayName, int version, Snapshot content) {}

    public record ExerciseView(UUID id, String name, String kind, String tutorialUrl) {}

    public record ParameterView(String code, String label, String unit, String valueType, BigDecimal min, BigDecimal max) {}

    public record TeacherOverview(int activeStudents, int publishedPlans, int plansWithDrafts, List<PlanSummary> recentPlans) {}
}
