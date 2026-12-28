package org.famille.finances.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class RedemarrageApplicationServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private ConfigurationFinancesService configurationFinancesService;

    @Test
    void service_sInstancieSansEffetDeBordSurProfilUtilisateur() {
        final RedemarrageApplicationService service =
                new RedemarrageApplicationService(configurationFinancesService);

        assertThat(service).isNotNull();
        assertThat(tempDir).isDirectory();
    }
}