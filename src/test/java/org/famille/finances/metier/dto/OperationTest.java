package org.famille.finances.metier.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.filter;

class OperationTest {

    @BeforeEach
    void setUp() {
    }

    @Test
    void testTransforme() {
        // Setup
        final Operation operationUnderTest =
                new Operation(0L, 1L, 2L, "label", BigDecimal.ZERO, TypeTransaction.PEREQUATION,
                        TypeFrequence.UNIQUE, 3, LocalDate.of(2020, 1, 2),
                        null);
        // Run the test
        final OperationAffichage operationAffichage =
                operationUnderTest.transforme(LocalDate.of(2020, 1, 3));
        final OperationAffichage operationAffichage2 = new OperationAffichage(0, 1, 2, "label",
                BigDecimal.ZERO, TypeTransaction.PEREQUATION, TypeFrequence.UNIQUE,
                LocalDate.of(2020, 1, 3), 3, LocalDate.of(2020, 1, 2),
                null);
        assertThat(operationAffichage).isEqualTo(operationAffichage2);
    }
    @Test
    void testActiveACetteDate_Unique() {
        // Setup
        final Operation operationUnderTest =
                new Operation(0L, 0L, 0L, "label", BigDecimal.ZERO, TypeTransaction.PEREQUATION,
                        TypeFrequence.UNIQUE, 0, LocalDate.of(2020, 1, 2),
                        null);
        // Run the test
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 1))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 3))).isFalse();
    }

    @Test
    void testActiveACetteDate_Hebdomadaire() {
        // Setup
        final Operation operationUnderTest =
                new Operation(0L, 0L, 0L, "label", BigDecimal.ZERO,
                        TypeTransaction.PEREQUATION,
                        TypeFrequence.HEBDOMADAIRE, 2, LocalDate.of(2020, 1, 2),
                        LocalDate.of(2020, 2, 1));
        // Run the test0
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 1))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 3))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 9))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 16))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 2, 3))).isFalse();
    }

    @Test
    void testActiveACetteDate_Mensuel() {
        // Setup
        final Operation operationUnderTest =
                new Operation(0L, 0L, 0L, "label", BigDecimal.ZERO, TypeTransaction.PEREQUATION,
                        TypeFrequence.MENSUEL, 2, LocalDate.of(2020, 1, 2),
                        LocalDate.of(2020, 4, 1));
        // Run the test
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 1))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 2, 2))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 3, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 4, 2))).isFalse();
    }

    @Test
    void testActiveACetteDate_Annuel() {
        // Setup
        final Operation operationUnderTest =
                new Operation(0L, 0L, 0L, "label", BigDecimal.ZERO, TypeTransaction.PEREQUATION,
                        TypeFrequence.ANNUEL, 2, LocalDate.of(2020, 1, 2),
                        LocalDate.of(2023, 1, 1));
        // Run the test
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 1))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2020, 1, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2021, 1, 2))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2022, 1, 2))).isTrue();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2023, 1, 2))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2022, 2, 2))).isFalse();
        assertThat(operationUnderTest.activeACetteDate(LocalDate.of(2022, 1, 3))).isFalse();
    }
}
