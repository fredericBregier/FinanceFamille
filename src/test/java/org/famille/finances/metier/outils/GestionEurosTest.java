package org.famille.finances.metier.outils;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Test
    void depuisDouble_etDepuisDoubleString_gerentVirguleEtEspaces() {
        assertThat(GestionEuros.depuisDouble(12.345)).isEqualByComparingTo("12.35");
        assertThat(GestionEuros.depuisDoubleString(" 1 234,565 ".replace(" ", "")))
                .isEqualByComparingTo("1234.57");
        assertThat(GestionEuros.depuisDoubleString("99.124")).isEqualByComparingTo("99.12");
        assertThatThrownBy(() -> GestionEuros.depuisDoubleString("abc"))
                .isInstanceOf(NumberFormatException.class);
    }

    @Test
    void formatage_groupeLesMilliersEtGereNegatifsEtSansArrondi() {
        assertThat(GestionEuros.formaterGroupesMilliers(null)).isEqualTo("0");
        assertThat(GestionEuros.formaterGroupesMilliers(new BigDecimal("1234567")))
                .isEqualTo("1 234 567");
        assertThat(GestionEuros.formaterGroupesMilliers(new BigDecimal("-9876.54")))
                .isEqualTo("-9 876.54");

        assertThat(GestionEuros.formaterMontant(new BigDecimal("1234.567")))
                .isEqualTo("1 234.57");
        assertThat(GestionEuros.formaterEuros(new BigDecimal("1234.567")))
                .isEqualTo("1 234.57 €");

        assertThat(GestionEuros.formaterMontantSansArrondi(new BigDecimal("1234.5678")))
                .isEqualTo("1 234.5678");
        assertThat(GestionEuros.formaterEurosSansArrondi(new BigDecimal("-50.123")))
                .isEqualTo("-50.123 €");
    }
}