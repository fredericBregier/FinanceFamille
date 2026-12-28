package org.famille.finances.backend.nature;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.metier.dto.Nature;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class NatureRepositoryTest {

    @Inject
    NatureRepository natureRepository;

    @Test
    void crudNature_creeMetAJourEtSupprime() {
        final Nature cree = natureRepository.creerNature("NatureTestCrud");
        assertThat(cree.id()).isPositive();
        assertThat(natureRepository.listAllNatures()).extracting(Nature::libelle)
                .contains("NatureTestCrud");

        final Nature modifie = new Nature(cree.id(), "NatureModifiee");
        natureRepository.updateNature(modifie);
        assertThat(natureRepository.listAllNatures()).extracting(Nature::libelle)
                .contains("NatureModifiee");

        natureRepository.deleteNature(modifie);
        assertThat(natureRepository.listAllNatures()).extracting(Nature::id)
                .doesNotContain(cree.id());
    }
}
