package org.famille.finances.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SauvegardeConfigurationServiceTest {

    @TempDir
    Path tempDir;
    @Mock
    private ConfigurationFinancesService configurationService;

    @Test
    void enregistrerSurchargesAutomatiquement_creeLeFichierProperties() throws IOException {
        final Path fichierConfig = tempDir.resolve("config").resolve("application.properties");
        when(configurationService.fichierConfiguration()).thenReturn(fichierConfig);
        when(configurationService.cheminBaseCourante())
                .thenReturn(tempDir.resolve("donnees").resolve("finances"));
        when(configurationService.cheminBddSaisi()).thenReturn("");
        when(configurationService.cheminSauvegardeSaisi()).thenReturn("");
        when(configurationService.getMaxBackups()).thenReturn(12);
        when(configurationService.getNomBaseCourant()).thenReturn("finances");
        when(configurationService.getHistoriqueBases()).thenReturn(List.of("finances"));
        when(configurationService.getMaxHistorique()).thenReturn(10);
        when(configurationService.getAnneesFutures()).thenReturn(30);
        when(configurationService.isExclureVirementsDefaut()).thenReturn(true);
        when(configurationService.getProjectionAnnees()).thenReturn(5);
        when(configurationService.getMinAnneeProjection()).thenReturn(2020);
        when(configurationService.getMaxAnneeProjection()).thenReturn(2120);
        when(configurationService.dossierBdd()).thenReturn(tempDir.resolve("donnees"));
        when(configurationService.dossierSauvegardes()).thenReturn(tempDir.resolve("sauvegardes"));

        final SauvegardeConfigurationService service =
                new SauvegardeConfigurationService(configurationService);
        service.enregistrerSurchargesAutomatiquement();

        assertThat(Files.exists(fichierConfig)).isTrue();
        assertThat(Files.readString(fichierConfig)).contains("finances.stockage.max-backups=12");
    }
}
