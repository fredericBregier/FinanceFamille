package org.famille.finances.backend;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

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
}
