package org.famille.finances.backend.compte;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TauxInteret;
import org.famille.finances.metier.dto.TypeCompte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class TauxRepositoryTest {

    @Inject
    CompteRepository compteRepository;

    @Inject
    TauxRepository tauxRepository;

    @Test
    void crudTaux_creeRelitMetAJourEtSupprime() {
        final Compte compte = compteRepository.creerCompte(new Compte(
                0L, "LivretTaux", new BigDecimal("1000.00"),
                LocalDate.of(2025, 1, 1), TypeCompte.LIVRET, new TreeMap<>()));

        final LocalDate d = LocalDate.of(2025, 1, 1);
        final TauxInteret cree =
                tauxRepository.creerTauxInterets(compte.id(), d, new BigDecimal("3.00"));
        assertThat(tauxRepository.tauxInterets(compte.id())).containsKey(d);

        tauxRepository.updateTaux(
                new TauxInteret(cree.id(), compte.id(), d, new BigDecimal("2.50")));
        assertThat(tauxRepository.tauxInterets(compte.id()).get(d).taux()).isEqualByComparingTo(
                "2.50");

        tauxRepository.deleteTauxInterets(compte.id());
        assertThat(tauxRepository.tauxInterets(compte.id())).isEmpty();
    }
}
