package org.famille.finances.backend;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.Cache;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
class ServiceSauvegardeH2Test {

    @Inject
    ServiceSauvegardeH2 serviceSauvegardeH2;

    @TempDir
    Path tempDir;

    @Test
    void construireChemins_ajoutentExtensionAttendue() {
        final Path sql = serviceSauvegardeH2.construireCheminSql(tempDir.resolve("backup").toFile(),
                tempDir);
        final Path zip = serviceSauvegardeH2.construireCheminZip(tempDir.resolve("backup").toFile(),
                tempDir);

        assertThat(sql.getFileName().toString()).endsWith(".sql");
        assertThat(zip.getFileName().toString()).endsWith(".zip");
    }

    @Test
    void construireCheminSqlEtZip_normaliseExtensionEtRepli() {
        final AgroalDataSource ds = mock(AgroalDataSource.class);
        final EntityManager em = mock(EntityManager.class);
        final EntityManagerFactory emf = mock(EntityManagerFactory.class);
        final ConfigurationFinancesService cfg = mock(ConfigurationFinancesService.class);
        when(cfg.dossierSauvegardes()).thenReturn(Path.of("/tmp/sav"));

        final ServiceSauvegardeH2 svc = new ServiceSauvegardeH2(ds, em, emf, cfg);

        assertThat(svc.construireCheminSql(new File("dump"), null).toString()).endsWith("dump.sql");
        assertThat(svc.construireCheminZip(new File("archive.ZIP"), null).toString()).endsWith(
                "archive.zip");
        assertThat(svc.construireCheminSql(new File(".sql"), Path.of("/tmp/repli")).toString())
                .endsWith(ServiceSauvegardeH2.FICHIER_SQL_DEFAUT);
    }

    @Test
    void importerScriptSql_fichierAbsent_rejette() {
        final AgroalDataSource ds = mock(AgroalDataSource.class);
        final EntityManager em = mock(EntityManager.class);
        final EntityManagerFactory emf = mock(EntityManagerFactory.class);
        final ConfigurationFinancesService cfg = mock(ConfigurationFinancesService.class);

        final ServiceSauvegardeH2 svc = new ServiceSauvegardeH2(ds, em, emf, cfg);

        assertThatThrownBy(() -> svc.importerScriptSql(Path.of("/tmp/inexistant-xyz-12345.sql")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void exporterEtImporterScriptSql_executentSqlEtVidentCache(@TempDir final Path tempDir) throws
            Exception {
        final AgroalDataSource ds = mock(AgroalDataSource.class);
        final Connection conn = mock(Connection.class);
        final Statement stmt = mock(Statement.class);
        final EntityManager em = mock(EntityManager.class);
        final EntityManagerFactory emf = mock(EntityManagerFactory.class);
        final Cache cache = mock(Cache.class);
        final ConfigurationFinancesService cfg = mock(ConfigurationFinancesService.class);

        when(ds.getConnection()).thenReturn(conn);
        when(conn.createStatement()).thenReturn(stmt);
        when(emf.getCache()).thenReturn(cache);

        final Path script = tempDir.resolve("dump.sql");
        final ServiceSauvegardeH2 svc = new ServiceSauvegardeH2(ds, em, emf, cfg);

        final Path exporte = svc.exporterScriptSql(script);
        assertThat(exporte).isEqualTo(script.toAbsolutePath().normalize());
        verify(stmt).execute(org.mockito.ArgumentMatchers.startsWith("SCRIPT TO '"));

        Files.writeString(script, "-- empty");
        svc.importerScriptSql(script);
        verify(stmt).execute("DROP ALL OBJECTS");
        verify(stmt).execute(org.mockito.ArgumentMatchers.startsWith("RUNSCRIPT FROM '"));
        verify(em).clear();
        verify(cache).evictAll();
    }
}
