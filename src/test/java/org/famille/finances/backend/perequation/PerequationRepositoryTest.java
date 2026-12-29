package org.famille.finances.backend.perequation;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.backend.compte.CompteRepository;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class PerequationRepositoryTest {

    @Inject
    PerequationRepository perequationRepository;

    @Inject
    CompteRepository compteRepository;

    @Test
    void listerPerequationsEtInteretsPlage_filtreParType() {
        final Compte compte = compteRepository.creerCompte(
                new Compte(0L, "TestPerPlage", new BigDecimal("500.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.LIVRET, new TreeMap<>()));

        final Perequation p = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 1), new BigDecimal("500.00"),
                        "Init", TypeTransaction.PEREQUATION, true));
        final Perequation i = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 16), new BigDecimal("1.25"),
                        "Intérêts", TypeTransaction.INTERET, true));

        final List<Perequation> pereqs =
                perequationRepository.listerPerequationsPlage(compte.id(), LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 31));
        final List<Perequation> interets =
                perequationRepository.listerInteretsPlage(compte.id(), LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 31));

        assertThat(pereqs).extracting(Perequation::id).contains(p.id()).doesNotContain(i.id());
        assertThat(interets).extracting(Perequation::id).contains(i.id()).doesNotContain(p.id());
    }

    @Test
    void crudEtDernierAvantDate_etFiltresAutomatiques() {
        final Compte compte = compteRepository.creerCompte(
                new Compte(0L, "TestPerCrud", new BigDecimal("500.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.LIVRET, new TreeMap<>()));

        final Perequation manuelle = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 10),
                        new BigDecimal("520.00"), "Pointage", TypeTransaction.PEREQUATION, false));
        final Perequation auto = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 2, 1), new BigDecimal("540.00"),
                        "Auto", TypeTransaction.PEREQUATION, true));
        final Perequation interet = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 16), new BigDecimal("1.50"),
                        "Int", TypeTransaction.INTERET, true));

        assertThat(perequationRepository.perequationADate(compte.id(),
                LocalDate.of(2025, 1, 10))).isPresent();
        assertThat(perequationRepository.interetADate(compte.id(),
                LocalDate.of(2025, 1, 16))).isPresent();

        assertThat(perequationRepository.dernierPerequationAvantDate(compte.id(),
                LocalDate.of(2025, 2, 15), Optional.empty())).map(Perequation::id)
                .contains(auto.id());
        assertThat(perequationRepository.dernierPerequationAvantDate(compte.id(),
                LocalDate.of(2025, 2, 15), Optional.of(false))).map(Perequation::id)
                .contains(manuelle.id());

        perequationRepository.updatePerequationOuInteret(
                new Perequation(manuelle.id(), compte.id(), LocalDate.of(2025, 1, 10),
                        new BigDecimal("525.00"), "Maj", TypeTransaction.PEREQUATION, false));
        assertThat(perequationRepository.perequationADate(compte.id(),
                LocalDate.of(2025, 1, 10))).get().extracting(Perequation::montantReel)
                .satisfies(m -> assertThat(m).isEqualByComparingTo("525.00"));

        assertThat(perequationRepository.listerPerequationsPourNature(99L)).extracting(
                Perequation::id).contains(manuelle.id()).doesNotContain(auto.id());
        assertThat(perequationRepository.listerPerequationsPourNature(
                org.famille.finances.configuration.ConfigurationFinancesService.ID_INTERETS_OPERATION,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31))).isEmpty();

        perequationRepository.effacerInterets(compte.id(), LocalDate.of(2025, 1, 1));
        assertThat(perequationRepository.interetADate(compte.id(),
                LocalDate.of(2025, 1, 16))).isEmpty();

        perequationRepository.effacerPerequationsOuInterets(compte.id(), LocalDate.of(2025, 2, 1));
        assertThat(perequationRepository.perequationADate(compte.id(),
                LocalDate.of(2025, 2, 1))).isEmpty();

        perequationRepository.effacerPerequationOuInteret(manuelle.id());
        assertThat(perequationRepository.perequationADate(compte.id(),
                LocalDate.of(2025, 1, 10))).isEmpty();

        perequationRepository.effacerPerequationsOuInterets(compte.id());
        assertThat(
                perequationRepository.listerPerequationsPlage(compte.id(), LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 12, 31))).isEmpty();
    }
}
