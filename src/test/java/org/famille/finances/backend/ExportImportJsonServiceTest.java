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

    @Test
    void importExportJson_avecNullsCaracteresSpeciauxEtPerequationAuto_conserveIntegrite() {
        final String jsonEntree = """
                {
                  "formatVersion": 1,
                  "source": "test-unit",
                  "natures": [
                    { "id": 10, "libelle": "Courses \\"Bio\\" \\\\ ligne1\\n\\t€" }
                  ],
                  "comptes": [
                    {
                      "id": 20,
                      "nom": "Compte \\"Principal\\" \\\\ Épargne",
                      "balanceInitial": "1250.50",
                      "dateDebut": "2025-01-01",
                      "type": "COURANT"
                    }
                  ],
                  "taux": [
                    {
                      "id": 30,
                      "idCompte": 20,
                      "dateTaux": "2025-01-01",
                      "taux": "2.50"
                    }
                  ],
                  "operations": [
                    {
                      "id": 40,
                      "idCompte": 20,
                      "idNature": 10,
                      "label": "Achat \\"spécial\\"\\r\\navec \\\\ slash",
                      "montant": "42.75",
                      "typeTransaction": "DEPENSE",
                      "typeFrequence": "UNIQUE",
                      "frequence": 1,
                      "debut": "2025-03-15",
                      "fin": null,
                      "virement": null
                    }
                  ],
                  "perequations": [
                    {
                      "id": 50,
                      "idCompte": 20,
                      "date": "2025-03-31",
                      "montantReel": "1207.75",
                      "libelle": null,
                      "type": "PEREQUATION",
                      "isAutomatique": false
                    },
                    {
                      "id": 51,
                      "idCompte": 20,
                      "date": "2025-03-31",
                      "montantReel": "1207.75",
                      "libelle": "Auto à ignorer",
                      "type": "PEREQUATION",
                      "isAutomatique": true
                    }
                  ]
                }
                """;

        final ImportJsonService.ImportReport importReport =
                importJsonService.importFromJson(jsonEntree);
        assertThat(importReport.naturesImported()).isEqualTo(1);
        assertThat(importReport.comptesImported()).isEqualTo(1);
        assertThat(importReport.tauxImported()).isEqualTo(1);
        assertThat(importReport.operationsImported()).isEqualTo(1);
        assertThat(importReport.perequationsImported()).isEqualTo(1);

        final String exportJson = exportJsonService.exportToJson();
        assertThat(exportJson)
                .contains("Courses \\\"Bio\\\" \\\\ ligne1\\n\\t€")
                .contains("Compte \\\"Principal\\\" \\\\ Épargne")
                .contains("Achat \\\"spécial\\\"\\r\\navec \\\\ slash")
                .contains("\"fin\": null")
                .contains("\"virement\": null")
                .contains("\"libelle\": \"\"")
                .doesNotContain("Auto à ignorer");

        // Second round-trip pour vérifier qu'un re-import de l'export reste stable
        final ImportJsonService.ImportReport reimportReport =
                importJsonService.importFromJson(exportJson);
        assertThat(reimportReport).isEqualTo(importReport);
    }
}