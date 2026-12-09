package org.famille.finances.metier.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PerequationTest {

    private Perequation perequationUnderTest;

    @BeforeEach
    void setUp() {
        perequationUnderTest =
                new Perequation(0L, 0L, LocalDate.of(2020, 1, 1), new BigDecimal("0.00"), "libelle",
                        TypeTransaction.PEREQUATION, false);
    }

    @Test
    void testTransformePerequation() {
        // Setup
        final OperationAffichage expectedResult =
                new OperationAffichage(0L, 0L, 2L, "libelle", new BigDecimal("0.00"),
                        TypeTransaction.PEREQUATION, TypeFrequence.UNIQUE, LocalDate.of(2020, 1, 1),
                        0, LocalDate.of(2020, 1, 1), null, null);

        // Run the test
        final OperationAffichage result = perequationUnderTest.transformePerequation();

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testTransformeInteret() {
        // Setup
        final OperationAffichage expectedResult =
                new OperationAffichage(0L, 0L, 3L, "libelle", new BigDecimal("0.00"),
                        TypeTransaction.PEREQUATION, TypeFrequence.UNIQUE, LocalDate.of(2020, 1, 1),
                        1, LocalDate.of(2020, 1, 1), null, null);

        // Run the test
        final OperationAffichage result = perequationUnderTest.transformeInteret();

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testId() {
        assertThat(perequationUnderTest.id()).isEqualTo(0L);
    }

    @Test
    void testId_compte() {
        assertThat(perequationUnderTest.id_compte()).isEqualTo(0L);
    }

    @Test
    void testDate() {
        assertThat(perequationUnderTest.date()).isEqualTo(LocalDate.of(2020, 1, 1));
    }

    @Test
    void testMontant_reel() {
        assertThat(perequationUnderTest.montant_reel()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void testLibelle() {
        assertThat(perequationUnderTest.libelle()).isEqualTo("libelle");
    }

    @Test
    void testType() {
        assertThat(perequationUnderTest.type()).isEqualTo(TypeTransaction.PEREQUATION);
    }

    @Test
    void testIsAutomatique() {
        assertThat(perequationUnderTest.isAutomatique()).isFalse();
    }
}
