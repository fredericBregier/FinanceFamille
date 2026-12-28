package org.famille.finances.backend;

import io.quarkus.runtime.StartupEvent;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.backend.nature.NatureRepository;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class ReferentialSeederTest {

    @Inject
    ReferentialSeeder referentialSeeder;

    @Inject
    NatureRepository natureRepository;

    @Test
    void seed_estIdempotentSurLesNaturesDeBase() {
        referentialSeeder.seed(new StartupEvent());
        final int countApresPremierSeed = natureRepository.listAllNatures().size();

        assertThat(countApresPremierSeed).isGreaterThanOrEqualTo(4);
        assertThat(natureRepository.findById(
                ConfigurationFinancesService.ID_SOLDE_OPERATION)).isNotNull();
        assertThat(natureRepository.findById(
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION)).isNotNull();
        assertThat(natureRepository.findById(
                ConfigurationFinancesService.ID_INTERETS_OPERATION)).isNotNull();
        assertThat(natureRepository.findById(
                ConfigurationFinancesService.ID_VIREMENT_OPERATION)).isNotNull();

        referentialSeeder.seed(new StartupEvent());
        final int countApresSecondSeed = natureRepository.listAllNatures().size();

        assertThat(countApresSecondSeed).isEqualTo(countApresPremierSeed);
    }
}