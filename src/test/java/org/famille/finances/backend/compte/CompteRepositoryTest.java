package org.famille.finances.backend.compte;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TypeCompte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class CompteRepositoryTest {

    @Inject
    CompteRepository compteRepository;

    @Test
    void crudCompte_creeMetAJourEtSupprime() {
        final Compte cree = compteRepository.creerCompte(new Compte(
                0L, "CompteTestCrud", new BigDecimal("250.00"),
                LocalDate.of(2025, 1, 1), TypeCompte.COURANT, new TreeMap<>()));

        assertThat(cree.id()).isPositive();
        final Optional<Compte> relu = compteRepository.recupererCompte(cree.id());
        assertThat(relu).isPresent();
        assertThat(relu.get().nom()).isEqualTo("CompteTestCrud");

        final Compte modifie = new Compte(cree.id(), "CompteModifie", new BigDecimal("300.00"),
                cree.dateDebut(), cree.type(), new TreeMap<>());
        compteRepository.updateCompte(modifie);
        assertThat(compteRepository.recupererCompte(cree.id()).get().nom()).isEqualTo(
                "CompteModifie");

        compteRepository.deleteCompte(modifie);
        assertThat(compteRepository.recupererCompte(cree.id())).isEmpty();
    }
}
