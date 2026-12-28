package org.famille.finances.metier.usecase;

import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CalculDeltaAjustementTest {

    @Mock
    private StatistiquesDepensesNatureService statistiquesDepensesNatureService;

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    private CalculDeltaAjustement cache;

    @BeforeEach
    void setUp() {
        cache = new CalculDeltaAjustement(
                new Interet(), statistiquesDepensesNatureService, jfxMetierInterface);
    }

    @Test
    void cacheProjection_metEnCacheEtRecuperePlageComplete() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        final YearMonth m2 = YearMonth.of(2025, 2);
        final Map<YearMonth, CalculDeltaAjustement.EntreeCacheProjectionMois> entries =
                new LinkedHashMap<>();
        entries.put(m1,
                new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("100.00"),
                        false));
        entries.put(m2,
                new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("200.00"),
                        true));

        cache.mettreEnCacheProjectionCompte(1L, entries);

        final Optional<NavigableMap<YearMonth, CalculDeltaAjustement.EntreeCacheProjectionMois>>
                res =
                cache.recupererCacheProjectionPlage(1L, m1, m2);
        assertThat(res).isPresent();
        assertThat(res.get().get(m1).soldeDebutMois()).isEqualByComparingTo("100.00");
        assertThat(res.get().get(m2).passageNegatif()).isTrue();
    }

    @Test
    void invaliderCacheProjectionCompte_invalideEtPropageAuxStats() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        cache.mettreEnCacheProjectionCompte(1L, Map.of(
                m1, new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("50.00"),
                        false)));

        cache.invaliderCacheProjectionCompte(1L, LocalDate.of(2025, 1, 1));
        assertThat(cache.recupererCacheProjectionPlage(1L, m1, m1)).isEmpty();

        cache.invalideDeltaCompte(1L, LocalDate.of(2025, 1, 1));
        verify(statistiquesDepensesNatureService).invaliderCacheCompte(1L);
    }

    @Test
    void viderCache_effaceToutesLesEntrees() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        cache.mettreEnCacheProjectionCompte(1L, Map.of(
                m1, new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("50.00"),
                        false)));

        cache.viderCache();

        assertThat(cache.recupererCacheProjectionPlage(1L, m1, m1)).isEmpty();
    }
}
