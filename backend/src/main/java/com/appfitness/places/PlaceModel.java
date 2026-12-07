package com.appfitness.places;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Contratos REST de lugares de entrenamiento e inventario (P0 #4). */
public final class PlaceModel {
    private PlaceModel() {}

    public enum PlaceKind { GYM, CENTER, HOME, OTHER }

    public record EquipmentItemView(String code, String name) {}

    public record EquipmentCategoryView(String code, String name, List<EquipmentItemView> items) {}

    /** Elemento del inventario. {@code retired} indica que el catálogo lo desactivó después de añadirlo (P-01). */
    public record PlaceItemView(String code, String name, String categoryCode, boolean retired) {}

    /**
     * Alta o edición completa de un lugar. El inventario se reemplaza entero (P-06).
     * Los topes de tamaño son de seguridad; los límites funcionales son configurables (P-09) y se validan en el servicio.
     */
    public record PlaceRequest(
            @NotNull @Size(max = 200) String name,
            @NotNull PlaceKind kind,
            @NotNull @Size(max = 200) List<@NotNull @Size(max = 100) String> equipment,
            @NotNull @Size(max = 200) List<@NotNull @Size(max = 200) String> customEquipment) {}

    /** Edición con control de concurrencia: {@code version} es la versión que el cliente leyó. */
    public record PlaceUpdate(
            @NotNull Integer version,
            @NotNull @Size(max = 200) String name,
            @NotNull PlaceKind kind,
            @NotNull @Size(max = 200) List<@NotNull @Size(max = 100) String> equipment,
            @NotNull @Size(max = 200) List<@NotNull @Size(max = 200) String> customEquipment) {
        PlaceRequest content() {
            return new PlaceRequest(name, kind, equipment, customEquipment);
        }
    }

    /** Vista del alumno propietario. */
    public record PlaceView(UUID id, String name, PlaceKind kind, List<PlaceItemView> equipment, List<String> customEquipment,
                            int version, Instant createdAt, Instant updatedAt, Instant archivedAt) {}

    /** Vista de solo lectura para el profesor vinculado: sin versión ni autoría de los cambios. */
    public record TeacherPlaceView(UUID id, String name, PlaceKind kind, List<PlaceItemView> equipment, List<String> customEquipment,
                                   Instant updatedAt) {}
}
