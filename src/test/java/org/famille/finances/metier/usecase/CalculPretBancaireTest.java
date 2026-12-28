package org.famille.finances.metier.usecase;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CalculPretBancaireTest {

    @Test
    void calculerMensualite_tauxZero() {
        final CalculPretBancaire.ResultatSimulationPret res = CalculPretBancaire.calculerMensualite(
                new BigDecimal("12000.00"),
                BigDecimal.ZERO,
                12,
                0,
                LocalDate.of(2025, 1, 1));

        assertThat(res.valide()).isTrue();
        assertThat(res.capitalEmprunte()).isEqualByComparingTo("12000.00");
        assertThat(res.mensualite()).isEqualByComparingTo("1000.00");
        assertThat(res.totalInterets()).isEqualByComparingTo("0.00");
    }

    @Test
    void calculerCapital_etMensualite_coherents() {
        final LocalDate debut = LocalDate.of(2025, 1, 1);
        final CalculPretBancaire.ResultatSimulationPret m = CalculPretBancaire.calculerMensualite(
                new BigDecimal("100000.00"),
                new BigDecimal("3.00"),
                120,
                0,
                debut);

        final CalculPretBancaire.ResultatSimulationPret c = CalculPretBancaire.calculerCapital(
                m.mensualite(),
                new BigDecimal("3.00"),
                120,
                0,
                debut);

        assertThat(m.valide()).isTrue();
        assertThat(c.valide()).isTrue();
        assertThat(c.capitalEmprunte()).isBetween(new BigDecimal("99000.00"),
                new BigDecimal("101000.00"));
        assertThat(m.dureeMois()).isEqualTo(120);
    }

    @Test
    void calculerDuree_tauxZero() {
        final CalculPretBancaire.ResultatSimulationPret res = CalculPretBancaire.calculerDuree(
                new BigDecimal("12000.00"),
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                0,
                LocalDate.of(2025, 1, 1));

        assertThat(res.valide()).isTrue();
        assertThat(res.dureeMois()).isEqualTo(12);
    }

    @Test
    void simulerRestant_retourneEtatValide() {
        final CalculPretBancaire.EtatPretVivant etat = CalculPretBancaire.simulerRestant(
                new BigDecimal("50000.00"),
                new BigDecimal("2.50"),
                new BigDecimal("1000.00"),
                LocalDate.of(2025, 1, 1));

        assertThat(etat.mensualiteSuffisante()).isTrue();
        assertThat(etat.capitalRestantDu()).isEqualByComparingTo("50000.00");
        assertThat(etat.mensualiteActuelle()).isEqualByComparingTo("1000.00");
        assertThat(etat.nombreVersementsRestants()).isPositive();
    }
}
