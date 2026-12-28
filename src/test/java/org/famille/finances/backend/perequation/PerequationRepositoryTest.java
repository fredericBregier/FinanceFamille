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
        final Compte compte = compteRepository.creerCompte(new Compte(
                0L, "TestPerPlage", new BigDecimal("500.00"), LocalDate.of(2025, 1, 1),
                TypeCompte.LIVRET, new TreeMap<>()));

        final Perequation p = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 1),
                        new BigDecimal("500.00"), "Init", TypeTransaction.PEREQUATION, true));
        final Perequation i = perequationRepository.ajouterPerequationOuInteret(
                new Perequation(0L, compte.id(), LocalDate.of(2025, 1, 16),
                        new BigDecimal("1.25"), "Intérêts", TypeTransaction.INTERET, true));

        final List<Perequation> pereqs = perequationRepository.listerPerequationsPlage(
                compte.id(), LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31));
        final List<Perequation> interets = perequationRepository.listerInteretsPlage(
                compte.id(), LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31));

        assertThat(pereqs).extracting(Perequation::id).contains(p.id()).doesNotContain(i.id());
        assertThat(interets).extracting(Perequation::id).contains(i.id()).doesNotContain(p.id());
    }
}
