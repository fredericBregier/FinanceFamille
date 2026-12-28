package org.famille.finances.backend;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class ExportImportJsonServiceTest {

    @Inject
    ExportJsonService exportJsonService;

    @Inject
    ImportJsonService importJsonService;

    @TempDir
    Path tempDir;

    @Test
    void exportToJson_etExportToFile_produisentDuJsonValide() throws IOException {
        final String json = exportJsonService.exportToJson();
        assertThat(json).isNotBlank().startsWith("{");

        final Path fichier = tempDir.resolve("export-test.json");
        exportJsonService.exportToFile(fichier);
        assertThat(Files.exists(fichier)).isTrue();

        final ImportJsonService.ImportReport rapport = importJsonService.importFromJson(json);
        assertThat(rapport).isNotNull();
        assertThat(rapport.formatResume()).isNotBlank();
    }
}
