package org.famille.finances.metier.outils;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class GestionEurosTest {

    @Test
    void arrondirEuros_arronditCorrectement() {
        assertThat(GestionEuros.arrondirEuros(new BigDecimal("12.345")))
                .isEqualByComparingTo("12.35");
        assertThat(GestionEuros.arrondirEuros(new BigDecimal("12.344")))
                .isEqualByComparingTo("12.34");
        assertThat(GestionEuros.arrondirEuros(new BigDecimal("0")))
                .isEqualByComparingTo("0.00");
        assertThat(GestionEuros.arrondirEuros(null))
                .isEqualByComparingTo("0.00");
    }
}
