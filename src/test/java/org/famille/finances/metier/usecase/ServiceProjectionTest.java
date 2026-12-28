package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.LigneProjectionMensuelle;
import org.famille.finances.metier.dto.PointProjectionMensuel;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class ServiceProjectionTest {

    @Mock
    private CalculParMois calculParMois;

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    @Mock
    private CalculDeltaAjustement calculDeltaAjustement;

    private ServiceProjection serviceProjection;

    @BeforeEach
    void setUp() {
        serviceProjection = new ServiceProjection(
                calculParMois, jfxMetierInterface, calculDeltaAjustement);
    }

    @Test
    void projeterSoldesDebutMois_rejetePlageInversee() {
        assertThatThrownBy(() -> serviceProjection.projeterSoldesDebutMois(
                List.of(1L), YearMonth.of(2025, 5), YearMonth.of(2025, 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void projeterSoldesDebutMois_retourneVideSiAucunCompte() {
        final List<PointProjectionMensuel> res = serviceProjection.projeterSoldesDebutMois(
                List.of(), YearMonth.of(2025, 1), YearMonth.of(2025, 3));
        assertThat(res).isEmpty();
    }

    @Test
    void construireLignesCroisees_agregationEtPassagesNegatifs() {
        final YearMonth ym = YearMonth.of(2025, 1);
        final List<PointProjectionMensuel> points = List.of(
                new PointProjectionMensuel(1L, "C1", ym, new BigDecimal("100.00")),
                new PointProjectionMensuel(2L, "C2", ym, new BigDecimal("50.00"))
        );

        final List<LigneProjectionMensuelle> lignes = serviceProjection.construireLignesCroisees(
                points, List.of(1L, 2L), Map.of(ym, Set.of(2L)));

        assertThat(lignes).hasSize(1);
        assertThat(lignes.getFirst().soldeGlobal()).isEqualByComparingTo("150.00");
        assertThat(lignes.getFirst().globalPassageNegatif()).isTrue();
        assertThat(lignes.getFirst().comptesPassageNegatif()).containsExactly(2L);
    }
}
