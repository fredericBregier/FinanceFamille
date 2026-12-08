package org.famille.finances.metier.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

class CompteTest {

    private Compte compteUnderTest;

    @BeforeEach
    void setUp() {
        compteUnderTest = new Compte(0L, "nom", BigDecimal.ZERO, LocalDate.now(),
                TypeCompte.COURANT,
                new TreeMap<>(Map.ofEntries(Map.entry(LocalDate.of(2020, 1, 1),
                        new TauxInteret(1, 0, LocalDate.now(), BigDecimal.ONE)))));
    }

    @Test
    void testTauxInteret() {
        // Setup
        // Run the test
        final BigDecimal result = compteUnderTest.tauxInteret(LocalDate.of(2020, 1, 1));

        // Verify the results
        assertThat(result).isEqualByComparingTo(BigDecimal.ONE);
        // Run the test
        final BigDecimal result2 = compteUnderTest.tauxInteret(LocalDate.of(2020, 1, 2));

        // Verify the results
        assertThat(result2).isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void testTauxInteret_absent() {
        // Setup
        // Run the test
        final BigDecimal result = compteUnderTest.tauxInteret(LocalDate.of(2019, 1, 1));

        // Verify the results
        assertThat(result).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
