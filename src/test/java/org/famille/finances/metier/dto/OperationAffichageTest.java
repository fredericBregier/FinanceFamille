package org.famille.finances.metier.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class OperationAffichageTest {

    private OperationAffichage operationAffichageUnderTest;

    @BeforeEach
    void setUp() {
        operationAffichageUnderTest =
                new OperationAffichage(0L, 0L, 0L, "label", new BigDecimal("0.00"),
                        TypeTransaction.PEREQUATION, LocalDate.of(2020, 1, 1), false);
    }

    @Test
    void testTransformeOperation() {
        // Setup
        final Operation expectedResult = new Operation(0L, 0L, 0L, "label", new BigDecimal("0.00"),
                TypeTransaction.PEREQUATION, TypeFrequence.UNIQUE, 0, LocalDate.of(2020, 1, 1),
                null, null);

        // Run the test
        final Operation result = operationAffichageUnderTest.transformeOperation();

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testTransformePerequation() {
        // Setup
        final Perequation expectedResult =
                new Perequation(0L, 0L, LocalDate.of(2020, 1, 1), new BigDecimal("0.00"), "label",
                        TypeTransaction.PEREQUATION, false);

        // Run the test
        final Perequation result = operationAffichageUnderTest.transformePerequation();

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testId() {
        assertThat(operationAffichageUnderTest.id()).isEqualTo(0L);
    }

    @Test
    void testId_compte() {
        assertThat(operationAffichageUnderTest.id_compte()).isEqualTo(0L);
    }

    @Test
    void testId_nature() {
        assertThat(operationAffichageUnderTest.id_nature()).isEqualTo(0L);
    }

    @Test
    void testLabel() {
        assertThat(operationAffichageUnderTest.label()).isEqualTo("label");
    }

    @Test
    void testMontant() {
        assertThat(operationAffichageUnderTest.montant()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void testTypeTransaction() {
        assertThat(operationAffichageUnderTest.typeTransaction())
                .isEqualTo(TypeTransaction.PEREQUATION);
    }

    @Test
    void testTypeFrequence() {
        assertThat(operationAffichageUnderTest.typeFrequence()).isEqualTo(TypeFrequence.UNIQUE);
    }

    @Test
    void testDate() {
        assertThat(operationAffichageUnderTest.date()).isEqualTo(LocalDate.of(2020, 1, 1));
    }

    @Test
    void testFrequence() {
        assertThat(operationAffichageUnderTest.frequence()).isEqualTo(0);
    }

    @Test
    void testDebut() {
        assertThat(operationAffichageUnderTest.debut()).isEqualTo(LocalDate.of(2020, 1, 1));
    }

    @Test
    void testFin() {
        assertThat(operationAffichageUnderTest.fin()).isNull();
    }
}
