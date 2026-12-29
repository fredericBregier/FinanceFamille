package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.LigneProjectionMensuelle;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.PointProjectionMensuel;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
        serviceProjection =
                new ServiceProjection(calculParMois, jfxMetierInterface, calculDeltaAjustement);
    }

    @Test
    void projeterSoldesDebutMois_rejetePlageInversee() {
        assertThatThrownBy(
                () -> serviceProjection.projeterSoldesDebutMois(List.of(1L), YearMonth.of(2025, 5),
                        YearMonth.of(2025, 1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void projeterSoldesDebutMois_retourneVideSiAucunCompte() {
        final List<PointProjectionMensuel> res =
                serviceProjection.projeterSoldesDebutMois(List.of(), YearMonth.of(2025, 1),
                        YearMonth.of(2025, 3));
        assertThat(res).isEmpty();
    }

    @Test
    void construireLignesCroisees_agregationEtPassagesNegatifs() {
        final YearMonth ym = YearMonth.of(2025, 1);
        final List<PointProjectionMensuel> points =
                List.of(new PointProjectionMensuel(1L, "C1", ym, new BigDecimal("100.00")),
                        new PointProjectionMensuel(2L, "C2", ym, new BigDecimal("50.00")));

        final List<LigneProjectionMensuelle> lignes =
                serviceProjection.construireLignesCroisees(points, List.of(1L, 2L),
                        Map.of(ym, Set.of(2L)));

        assertThat(lignes).hasSize(1);
        assertThat(lignes.getFirst().soldeGlobal()).isEqualByComparingTo("150.00");
        assertThat(lignes.getFirst().globalPassageNegatif()).isTrue();
        assertThat(lignes.getFirst().comptesPassageNegatif()).containsExactly(2L);
    }

    @Test
    void projeterSoldesDebutMois_utiliseCacheQuandPresent() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        final YearMonth m2 = YearMonth.of(2025, 2);
        final Compte c1 = new Compte(1L, "Principal", BigDecimal.ZERO, LocalDate.of(2025, 1, 1),
                TypeCompte.COURANT, new TreeMap<>());

        final NavigableMap<YearMonth, CalculDeltaAjustement.EntreeCacheProjectionMois> mapCache =
                new TreeMap<>();
        mapCache.put(m1,
                new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("100.00"),
                        false));
        mapCache.put(m2,
                new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("250.00"),
                        false));

        when(jfxMetierInterface.listerComptes()).thenReturn(List.of(c1));
        when(calculDeltaAjustement.recupererCacheProjectionPlage(1L, m1, m2)).thenReturn(
                Optional.of(mapCache));

        final List<PointProjectionMensuel> res =
                serviceProjection.projeterSoldesDebutMois(List.of(1L), m1, m2);

        assertThat(res).hasSize(2);
        assertThat(res.get(1).soldeDebutMois()).isEqualByComparingTo("250.00");
        verifyNoInteractions(calculParMois);
    }

    @Test
    void projeterSoldesDebutMois_calculeEtMetEnCacheSiAbsent() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        final Compte c1 = new Compte(1L, "Principal", BigDecimal.ZERO, LocalDate.of(2025, 1, 1),
                TypeCompte.COURANT, new TreeMap<>());
        final Perequation p1 =
                new Perequation(1L, 1L, LocalDate.of(2025, 1, 1), new BigDecimal("300.00"), "Auto",
                        TypeTransaction.PEREQUATION, true);
        final var precharge = mock(CalculParMois.DonneesPlagePrechargees.class);

        when(jfxMetierInterface.listerComptes()).thenReturn(List.of(c1));
        when(calculDeltaAjustement.recupererCacheProjectionPlage(1L, m1, m1)).thenReturn(
                Optional.empty());
        when(jfxMetierInterface.listerPerequationsPourCompte(1L, LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 1), Optional.of(Boolean.TRUE))).thenReturn(List.of(p1));
        when(calculParMois.prechargerPlage(1L, LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31))).thenReturn(precharge);
        when(calculParMois.genererListeOperationsMois(precharge, LocalDate.of(2025, 1, 1),
                p1)).thenReturn(List.of());

        final List<PointProjectionMensuel> res =
                serviceProjection.projeterSoldesDebutMois(List.of(1L), m1, m1);

        assertThat(res).hasSize(1);
        verify(calculParMois).dernierPerequation(LocalDate.of(2025, 1, 1), 1L);
        verify(calculDeltaAjustement).mettreEnCacheProjectionCompte(eq(1L), anyMap());
    }

    @Test
    void trierPoints_etDetecterPassagesNegatifsViaCache() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        final PointProjectionMensuel pB =
                new PointProjectionMensuel(2L, "zCompte", m1, BigDecimal.ONE);
        final PointProjectionMensuel pA =
                new PointProjectionMensuel(1L, "ACompte", m1, BigDecimal.TEN);

        assertThat(serviceProjection.trierPoints(List.of(pB, pA))).extracting(
                PointProjectionMensuel::compteId).containsExactly(1L, 2L);

        final Compte c1 = new Compte(1L, "Courant", BigDecimal.ZERO, LocalDate.of(2025, 1, 1),
                TypeCompte.COURANT, new TreeMap<>());
        when(jfxMetierInterface.listerComptes()).thenReturn(List.of(c1));
        final NavigableMap<YearMonth, CalculDeltaAjustement.EntreeCacheProjectionMois> cacheM1 =
                new TreeMap<>();
        cacheM1.put(m1, new CalculDeltaAjustement.EntreeCacheProjectionMois(BigDecimal.TEN, true));

        when(calculDeltaAjustement.recupererCacheProjectionPlage(1L, m1, m1)).thenReturn(
                Optional.of(cacheM1));

        final Map<YearMonth, Set<Long>> passages =
                serviceProjection.detecterPassagesNegatifsMensuels(List.of(1L), m1, m1);

        assertThat(passages.get(m1)).containsExactly(1L);
    }

    @Test
    void detecterPassagesNegatifsMensuels_sansCache_detectePassageSousZero() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        final LocalDate d1 = LocalDate.of(2025, 1, 1);
        final Compte c1 = new Compte(1L, "Courant", BigDecimal.ZERO,
                d1, TypeCompte.COURANT, new TreeMap<>());
        final Perequation p1 = new Perequation(1L, 1L, d1, new BigDecimal("50.00"),
                "Auto", TypeTransaction.PEREQUATION, true);
        final OperationAffichage depense = new OperationAffichage(
                10L, 1L, 2L, "Facture", new BigDecimal("120.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d1, 1, d1, null, null);

        when(jfxMetierInterface.listerComptes()).thenReturn(List.of(c1));
        when(calculDeltaAjustement.recupererCacheProjectionPlage(1L, m1, m1))
                .thenReturn(Optional.empty());
        when(jfxMetierInterface.listerPerequationsPourCompte(
                1L, d1, d1, Optional.of(Boolean.TRUE)))
                .thenReturn(List.of(p1));
        when(calculParMois.genererListeOperationsMois(1L, d1, p1))
                .thenReturn(List.of(depense));

        final Map<YearMonth, Set<Long>> res =
                serviceProjection.detecterPassagesNegatifsMensuels(List.of(1L), m1, m1);

        assertThat(res.get(m1)).containsExactly(1L);
    }

    @Test
    void construireLignesAnnuelles_avecEtSansPassagesNegatifs() {
        final YearMonth m2025 = YearMonth.of(2025, 1);
        final List<PointProjectionMensuel> points = List.of(
                new PointProjectionMensuel(1L, "C1", m2025, new BigDecimal("1000.00")),
                new PointProjectionMensuel(2L, "C2", m2025, new BigDecimal("500.00"))
        );

        final List<LigneProjectionMensuelle> sansPassage =
                serviceProjection.construireLignesCroiseesAnnuelles(points, List.of(1L, 2L),
                        Map.of());
        assertThat(sansPassage).hasSize(1);
        assertThat(sansPassage.getFirst().globalPassageNegatif()).isFalse();

        final List<LigneProjectionMensuelle> avecPassage =
                serviceProjection.construireLignesCroiseesAnnuelles(
                        points, List.of(1L, 2L), Map.of(YearMonth.of(2025, 6), Set.of(2L)));
        assertThat(avecPassage).hasSize(1);
        assertThat(avecPassage.getFirst().globalPassageNegatif()).isTrue();
        assertThat(avecPassage.getFirst().comptesPassageNegatif()).containsExactly(2L);
    }
}
