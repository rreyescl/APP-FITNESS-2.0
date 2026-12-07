package com.appfitness.catalog;

import com.appfitness.catalog.ExerciseCatalogFile.Entry;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Carga idempotente del catálogo en la tabla {@code exercise}, con la cuenta de migraciones (la de la aplicación solo
 * lee el catálogo). Volver a ejecutarla con el mismo archivo no inserta ni cambia nada. Nunca toca planificaciones:
 * cada versión guardada conserva su propia fotografía (D-023).
 * - Identificador estable por nombre (UUID v3 de «catalog:nombre»): el mismo en todos los entornos.
 * - Un nombre ya existente se actualiza: se conserva su URL si el archivo no trae una.
 * - Los ejercicios genéricos de la demo inicial (origen GENERIC) se desactivan: dejan de ofrecerse, pero siguen
 *   existiendo para las versiones que ya los usan. Si un genérico tiene el mismo nombre exacto que uno importado,
 *   pasa a ser ese ejercicio importado.
 */
public final class CatalogImporter {
    public record Report(int rowsRead, int uniqueNames, int withTutorial, int inserted, int updated, int deactivated) {}

    private final JdbcClient jdbc;
    private final Clock clock;

    public CatalogImporter(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public static UUID idFor(String name) {
        return UUID.nameUUIDFromBytes(("catalog:" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** Debe ejecutarse dentro de una transacción. */
    public Report run(ExerciseCatalogFile.Result file) {
        int inserted = 0;
        int updated = 0;
        for (Entry e : file.entries()) {
            Boolean wasInsert = jdbc.sql("""
                    INSERT INTO exercise (id, name, kind, tutorial_url, source, active)
                    VALUES (:id, :name, 'UNSPECIFIED', :url, 'CATALOG_IMPORT', true)
                    ON CONFLICT (name) DO UPDATE SET
                        tutorial_url = COALESCE(EXCLUDED.tutorial_url, exercise.tutorial_url),
                        source = 'CATALOG_IMPORT',
                        active = true
                    WHERE exercise.tutorial_url IS DISTINCT FROM COALESCE(EXCLUDED.tutorial_url, exercise.tutorial_url)
                       OR exercise.source <> 'CATALOG_IMPORT' OR NOT exercise.active
                    RETURNING (xmax = 0)
                    """).param("id", idFor(e.name())).param("name", e.name()).param("url", e.tutorialUrl())
                    .query(Boolean.class).optional().orElse(null);
            if (wasInsert == null) continue; // sin cambios
            if (wasInsert) inserted++; else updated++;
        }
        int deactivated = jdbc.sql("UPDATE exercise SET active = false WHERE source = 'GENERIC' AND active").update();
        Report report = new Report(file.rowsRead(), file.entries().size(), (int) file.withTutorial(), inserted, updated, deactivated);
        jdbc.sql("""
                INSERT INTO catalog_import (file_sha256, imported_at, rows_read, unique_names, inserted, updated, deactivated)
                VALUES (:sha, :at, :rows, :names, :ins, :upd, :deact)
                """).param("sha", file.sha256()).param("at", OffsetDateTime.now(clock)).param("rows", report.rowsRead())
                .param("names", report.uniqueNames()).param("ins", inserted).param("upd", updated).param("deact", deactivated).update();
        return report;
    }
}
