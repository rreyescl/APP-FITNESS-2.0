package com.appfitness.catalog;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Importación por línea de comandos (scripts/import-catalog.sh): se activa solo con {@code af.catalog.import-file}.
 * Usa la cuenta de migraciones, informa el resultado y, con {@code af.catalog.import-and-exit=true}, termina.
 */
@Component
@ConditionalOnProperty("af.catalog.import-file")
class CatalogImportRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CatalogImportRunner.class);
    private final Environment env;
    private final Clock clock;
    private final ConfigurableApplicationContext context;

    CatalogImportRunner(Environment env, Clock clock, ConfigurableApplicationContext context) {
        this.env = env;
        this.clock = clock;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path file = Path.of(env.getRequiredProperty("af.catalog.import-file"));
        if (!Files.isRegularFile(file)) throw new IllegalStateException("No existe el archivo del catálogo indicado");
        ExerciseCatalogFile.Result parsed = ExerciseCatalogFile.read(file);
        DriverManagerDataSource ds = new DriverManagerDataSource(
                env.getProperty("spring.flyway.url", env.getRequiredProperty("spring.datasource.url")),
                env.getRequiredProperty("spring.flyway.user"), env.getRequiredProperty("spring.flyway.password"));
        TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
        CatalogImporter.Report r = tx.execute(s -> new CatalogImporter(JdbcClient.create(ds), clock).run(parsed));
        log.info("Catálogo importado: filas={} ejercicios únicos={} con tutorial={} sin tutorial={} insertados={} actualizados={} genéricos desactivados={}",
                r.rowsRead(), r.uniqueNames(), r.withTutorial(), r.uniqueNames() - r.withTutorial(), r.inserted(), r.updated(), r.deactivated());
        parsed.duplicates().forEach(d -> log.info("Duplicado «{}» en filas {}: {}", d.name(), d.rows(), d.resolution()));
        parsed.rejected().forEach(x -> log.warn("Fila {} («{}»): {}", x.row(), x.name(), x.reason()));
        if (env.getProperty("af.catalog.import-and-exit", Boolean.class, false)) {
            System.exit(SpringApplication.exit(context, () -> 0));
        }
    }
}
