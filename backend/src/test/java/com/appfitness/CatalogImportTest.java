package com.appfitness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.appfitness.catalog.CatalogImporter;
import com.appfitness.catalog.ExerciseCatalogFile;
import com.appfitness.catalog.TutorialUrls;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Importación del catálogo de ejercicios con tutoriales. Los archivos de prueba son ficticios. Las escrituras en la base
 * se hacen dentro de una transacción que se revierte al final, para no alterar el catálogo de las demás pruebas.
 */
class CatalogImportTest extends IntegrationTest { // arranca el contexto: aplica las migraciones antes de probar
    static final Path REFERENCE = Path.of("..", "legacy", "data", "Entrenamientos", "SISTEMA", "EJERCICIOS.XLSX");

    @TempDir Path tmp;

    private Path fixture() throws Exception {
        return XlsxFixture.write(tmp,
                new String[]{"Ejercicio", "Video Tutorial"},
                new String[]{"Sentadilla ficticia ", "https://www.youtube.com/shorts/AbC123def45"},
                new String[]{"Remo ficticio", "https://www.youtube.com/watch?v=Xyz_987-abc"},
                new String[]{"Plancha ficticia", ""},
                new String[]{"Giro ficticio", null},
                new String[]{"Giro ficticio", "https://youtu.be/Qwe123rty45"},
                new String[]{"Sentadilla ficticia", ""},
                new String[]{"Sentadilla  ficticia", "https://www.youtube.com/shorts/Otro123vid1"},
                new String[]{"Salto ficticio", "http://www.youtube.com/shorts/AbC123def45"},
                new String[]{"Press ficticio", "https://vimeo.com/123456789"},
                new String[]{"Curl ficticio", "javascript:alert(1)"},
                new String[]{"", "https://www.youtube.com/shorts/SinNombre12"},
                new String[]{"", ""});
    }

    @Test @DisplayName("validación de URL: solo HTTPS y solo dominios de YouTube con forma de video")
    void urlValidation() {
        for (String ok : List.of("https://www.youtube.com/shorts/-zbesyTNztQ", "https://youtube.com/shorts/_DIqfJzUDPY",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=30s",
                "https://www.youtube.com/watch?feature=share&v=dQw4w9WgXcQ", "https://youtu.be/dQw4w9WgXcQ")) {
            assertThat(TutorialUrls.isAllowed(ok)).as(ok).isTrue();
        }
        for (String bad : List.of("http://www.youtube.com/shorts/-zbesyTNztQ", "https://vimeo.com/1", "javascript:alert(1)",
                "https://www.youtube.com.evil.example/shorts/-zbesyTNztQ", "https://evil.example/?u=https://youtu.be/dQw4w9WgXcQ",
                "https://user@www.youtube.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com:8443/watch?v=dQw4w9WgXcQ",
                "https://m.youtube.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com/channel/abcdefgh", "https://www.youtube.com/watch",
                "https://www.youtube.com/watch?v=<script>", " https://youtu.be/dQw4w9WgXcQ", "data:text/html,hola", "")) {
            assertThat(TutorialUrls.isAllowed(bad)).as(bad).isFalse();
        }
        assertThat(TutorialUrls.isAllowed(null)).isFalse();
    }

    @Test @DisplayName("lectura: recorta extremos, unifica duplicados exactos conservando la URL, no fusiona parecidos, descarta URL no permitidas")
    void parsing() throws Exception {
        ExerciseCatalogFile.Result r = ExerciseCatalogFile.read(fixture());
        assertThat(r.rowsRead()).isEqualTo(11);
        assertThat(r.entries()).extracting(ExerciseCatalogFile.Entry::name).containsExactly(
                "Sentadilla ficticia", "Remo ficticio", "Plancha ficticia", "Giro ficticio", "Sentadilla  ficticia", "Salto ficticio", "Press ficticio", "Curl ficticio");
        assertThat(r.entries().get(0).tutorialUrl()).isEqualTo("https://www.youtube.com/shorts/AbC123def45");
        assertThat(r.entries().get(3).tutorialUrl()).as("duplicado: primero vacío, luego con URL").isEqualTo("https://youtu.be/Qwe123rty45");
        assertThat(r.entries().get(2).tutorialUrl()).isNull();
        assertThat(r.entries().get(4).tutorialUrl()).as("nombre parecido: variante distinta, no se fusiona").isEqualTo("https://www.youtube.com/shorts/Otro123vid1");
        assertThat(r.entries().subList(5, 8)).allMatch(e -> e.tutorialUrl() == null);
        assertThat(r.duplicates()).extracting(ExerciseCatalogFile.Duplicate::name).containsExactly("Sentadilla ficticia", "Giro ficticio");
        assertThat(r.duplicates()).allMatch(d -> d.resolution().contains("se conserva la URL"));
        assertThat(r.rejected()).hasSize(4);
        assertThat(r.rejected()).extracting(ExerciseCatalogFile.Rejected::reason).anyMatch(s -> s.contains("sin nombre"));
        assertThat(r.withTutorial()).isEqualTo(4);
    }

    @Test @DisplayName("cabecera inesperada: no importa nada")
    void wrongHeader() throws Exception {
        Path f = XlsxFixture.write(tmp, new String[]{"Nombre", "Link"}, new String[]{"X", "https://youtu.be/dQw4w9WgXcQ"});
        assertThatThrownBy(() -> ExerciseCatalogFile.read(f)).hasMessageContaining("Cabecera inesperada");
    }

    /** Ejecuta en una transacción de la cuenta de migraciones y la revierte. */
    private void inRollback(Consumer<JdbcClient> work) {
        SingleConnectionDataSource ds = new SingleConnectionDataSource(TestSupport.env("AF_TEST_DB_URL"),
                TestSupport.env("AF_DB_MIGRATOR_USER"), TestSupport.env("AF_DB_MIGRATOR_PASSWORD"), true);
        try {
            TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
            tx.executeWithoutResult(status -> {
                work.accept(JdbcClient.create(ds));
                status.setRollbackOnly();
            });
        } finally {
            ds.destroy();
        }
    }

    @Test @DisplayName("importación idempotente: la segunda ejecución no inserta ni cambia nada; los genéricos se desactivan sin borrarse")
    void idempotentImport() throws Exception {
        ExerciseCatalogFile.Result file = ExerciseCatalogFile.read(fixture());
        inRollback(jdbc -> {
            int generics = jdbc.sql("SELECT count(*) FROM exercise WHERE source = 'GENERIC'").query(Integer.class).single();
            // Un genérico con el mismo nombre exacto pasa a ser el importado (sin duplicar).
            jdbc.sql("INSERT INTO exercise (id, name, kind, source) VALUES (gen_random_uuid(), 'Remo ficticio', 'REPETITIONS', 'GENERIC')").update();
            CatalogImporter importer = new CatalogImporter(jdbc, Clock.systemUTC());
            CatalogImporter.Report first = importer.run(file);
            assertThat(first.inserted()).isEqualTo(7);
            assertThat(first.updated()).isEqualTo(1);
            assertThat(first.deactivated()).isEqualTo(generics);
            assertThat(jdbc.sql("SELECT count(*) FROM exercise WHERE name = 'Remo ficticio'").query(Integer.class).single()).isEqualTo(1);
            assertThat(jdbc.sql("SELECT tutorial_url FROM exercise WHERE name = 'Remo ficticio'").query(String.class).single())
                    .isEqualTo("https://www.youtube.com/watch?v=Xyz_987-abc");
            assertThat(jdbc.sql("SELECT count(*) FROM exercise WHERE source = 'GENERIC' AND NOT active").query(Integer.class).single()).isEqualTo(generics);
            assertThat(jdbc.sql("SELECT count(*) FROM exercise WHERE active").query(Integer.class).single()).isEqualTo(8);

            CatalogImporter.Report second = importer.run(file);
            assertThat(second.inserted()).isZero();
            assertThat(second.updated()).isZero();
            assertThat(second.deactivated()).isZero();
            assertThat(jdbc.sql("SELECT count(*) FROM exercise WHERE source = 'CATALOG_IMPORT'").query(Integer.class).single()).isEqualTo(8);
            assertThat(jdbc.sql("SELECT count(*) FROM catalog_import").query(Integer.class).single()).isEqualTo(2);
            // Identificador estable: el mismo en cualquier entorno.
            assertThat(jdbc.sql("SELECT id FROM exercise WHERE name = 'Plancha ficticia'").query(java.util.UUID.class).single())
                    .isEqualTo(CatalogImporter.idFor("Plancha ficticia"));
            // Una URL ya guardada no se pierde si una importación posterior no trae URL para ese nombre.
            jdbc.sql("UPDATE exercise SET tutorial_url = 'https://youtu.be/Guardada123' WHERE name = 'Plancha ficticia'").update();
            assertThat(importer.run(file).updated()).isZero();
            assertThat(jdbc.sql("SELECT tutorial_url FROM exercise WHERE name = 'Plancha ficticia'").query(String.class).single()).isEqualTo("https://youtu.be/Guardada123");
        });
    }

    @Test @DisplayName("la base rechaza URL de tutorial fuera de YouTube por HTTPS")
    void databaseConstraint() {
        for (String bad : List.of("http://www.youtube.com/shorts/AbC123def45", "https://evil.example/shorts/AbC123def45", "javascript:alert(1)")) {
            inRollback(jdbc -> assertThatThrownBy(() -> jdbc.sql("INSERT INTO exercise (id, name, kind, tutorial_url) VALUES (gen_random_uuid(), 'Malo', 'UNSPECIFIED', :u)")
                    .param("u", bad).update()).as(bad).isInstanceOf(DataAccessException.class));
        }
    }

    @Test @DisplayName("archivo de referencia (solo lectura): 67 filas, 66 ejercicios, 65 con tutorial, 1 duplicado resuelto y el archivo no cambia")
    void referenceFile() throws Exception {
        assumeTrue(Files.isRegularFile(REFERENCE), "el archivo de referencia no está en este entorno (legacy/ no se publica)");
        String before = sha(REFERENCE);
        long modified = Files.getLastModifiedTime(REFERENCE).toMillis();
        ExerciseCatalogFile.Result r = ExerciseCatalogFile.read(REFERENCE);
        assertThat(r.rowsRead()).isEqualTo(67);
        assertThat(r.entries()).hasSize(66);
        assertThat(r.withTutorial()).isEqualTo(65);
        assertThat(r.duplicates()).hasSize(1);
        assertThat(r.duplicates().get(0).resolution()).contains("se conserva la URL");
        assertThat(r.rejected()).isEmpty();
        assertThat(r.entries()).allMatch(e -> e.tutorialUrl() == null || TutorialUrls.isAllowed(e.tutorialUrl()));
        assertThat(r.entries()).allMatch(e -> e.name().equals(e.name().strip()));
        inRollback(jdbc -> {
            CatalogImporter.Report rep = new CatalogImporter(jdbc, Clock.systemUTC()).run(r);
            assertThat(rep.uniqueNames()).isEqualTo(66);
            assertThat(jdbc.sql("SELECT count(*) FROM exercise WHERE source = 'CATALOG_IMPORT' AND tutorial_url IS NOT NULL").query(Integer.class).single()).isEqualTo(65);
            assertThat(new CatalogImporter(jdbc, Clock.systemUTC()).run(r).inserted()).isZero();
        });
        assertThat(sha(REFERENCE)).isEqualTo(before);
        assertThat(Files.getLastModifiedTime(REFERENCE).toMillis()).isEqualTo(modified);
    }

    private static String sha(Path p) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));
    }
}
