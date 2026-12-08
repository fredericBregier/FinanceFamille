package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TauxInteret;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.outils.GestionEuros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;

class InteretTest {

    private Interet interetUnderTest;

    @BeforeEach
    void setUp() {
        interetUnderTest = new Interet();
    }

    @Test
    void testCalculInteretQuinzaine() {
        // Setup
        final Compte compte =
                new Compte(0L, "nom", new BigDecimal("0.00"), LocalDate.of(2020, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>(Map.ofEntries(
                        Map.entry(LocalDate.of(2020, 1, 1),
                                new TauxInteret(0L, 0L, LocalDate.of(2020, 1, 1),
                                        new BigDecimal("24.00"))))));

        // Run the test
        final BigDecimal result =
                interetUnderTest.calculInteretQuinzaine(compte, new BigDecimal("100.00"),
                        LocalDate.of(2020, 1, 1));

        // Verify the results
        assertThat(result).isEqualTo(new BigDecimal("1.00"));
    }

    @Test
    void testCalculerInteretsQuinzaine() {
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("100.00"),
                new BigDecimal("24.00"))).isEqualTo(new BigDecimal("1.00"));

        assertThat(Interet.calculerInteretsQuinzaine(null,
                new BigDecimal("24.00"))).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("100.00"),
                null)).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("0.00"),
                new BigDecimal("24.00"))).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("-10.00"),
                new BigDecimal("24.00"))).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("100.00"),
                new BigDecimal("-24.00"))).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));
        assertThat(Interet.calculerInteretsQuinzaine(new BigDecimal("100.00"),
                new BigDecimal("0.00"))).isEqualTo(GestionEuros.arrondirEuros(BigDecimal.ZERO));

    }
}
