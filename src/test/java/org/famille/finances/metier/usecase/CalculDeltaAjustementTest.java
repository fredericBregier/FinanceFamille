package org.famille.finances.metier.usecase;

import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.ResumeAnnuelCompte;
import org.famille.finances.metier.dto.TauxInteret;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalculDeltaAjustementTest {

    private static final long COMPTE_ID = 1L;
    private static final long NATURE_COURANTE = 10L;

    @Mock
    private StatistiquesDepensesNatureService statistiquesDepensesNatureService;

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    private CalculDeltaAjustement service;

    @BeforeEach
    void setUp() {
        service = new CalculDeltaAjustement(
                new Interet(), statistiquesDepensesNatureService, jfxMetierInterface);
        lenient().when(jfxMetierInterface.recupererOperationsADate(eq(COMPTE_ID), any()))
                .thenReturn(List.of());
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

        service.mettreEnCacheProjectionCompte(COMPTE_ID, entries);

        final Optional<NavigableMap<YearMonth, CalculDeltaAjustement.EntreeCacheProjectionMois>>
                res = service.recupererCacheProjectionPlage(COMPTE_ID, m1, m2);
        assertThat(res).isPresent();
        assertThat(res.get().get(m1).soldeDebutMois()).isEqualByComparingTo("100.00");
        assertThat(res.get().get(m2).passageNegatif()).isTrue();
    }

    @Test
    void invaliderCacheProjectionCompte_invalideEtPropageAuxStats() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        service.mettreEnCacheProjectionCompte(COMPTE_ID, Map.of(
                m1, new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("50.00"),
                        false)));

        service.invaliderCacheProjectionCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));
        assertThat(service.recupererCacheProjectionPlage(COMPTE_ID, m1, m1)).isEmpty();

        service.invalideDeltaCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));
        verify(statistiquesDepensesNatureService).invaliderCacheCompte(COMPTE_ID);
    }

    @Test
    void viderCache_effaceToutesLesEntrees() {
        final YearMonth m1 = YearMonth.of(2025, 1);
        service.mettreEnCacheProjectionCompte(COMPTE_ID, Map.of(
                m1, new CalculDeltaAjustement.EntreeCacheProjectionMois(new BigDecimal("50.00"),
                        false)));

        service.viderCache();

        assertThat(service.recupererCacheProjectionPlage(COMPTE_ID, m1, m1)).isEmpty();
    }

    @Test
    void calculerResumeAnnuelCompte_sansPerequationManuelle_deltaZeroEtFinAnnee() {
        final Compte compte = compteSansInterets(new BigDecimal("1000.00"));
        final LocalDate ref = LocalDate.of(2025, 6, 15);
        final LocalDate debutAnnee = LocalDate.of(2025, 1, 1);
        final LocalDate finAnnee = LocalDate.of(2025, 12, 31);

        when(jfxMetierInterface.recupererCompte(COMPTE_ID)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, finAnnee, Optional.of(Boolean.FALSE))).thenReturn(Optional.empty());
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, debutAnnee, Optional.of(Boolean.TRUE))).thenReturn(Optional.empty());
        when(jfxMetierInterface.recupererOperationsADate(COMPTE_ID, LocalDate.of(2025, 3, 10)))
                .thenReturn(List.of(
                        operation(1L, TypeTransaction.RECETTE, NATURE_COURANTE,
                                new BigDecimal("500.00"), null),
                        operation(2L, TypeTransaction.DEPENSE, NATURE_COURANTE,
                                new BigDecimal("200.00"), null)));

        final ResumeAnnuelCompte resume = service.calculerResumeAnnuelCompte(COMPTE_ID, ref);

        assertThat(resume.compteId()).isEqualTo(COMPTE_ID);
        assertThat(resume.dateReference()).isEqualTo(finAnnee);
        assertThat(resume.recettes()).isEqualByComparingTo("500.00");
        assertThat(resume.depenses()).isEqualByComparingTo("200.00");
        assertThat(resume.delta()).isEqualByComparingTo("0.00");
    }

    private static Compte compteSansInterets(final BigDecimal soldeInitial) {
        return new Compte(COMPTE_ID, "Courant", soldeInitial, LocalDate.of(2020, 1, 1),
                TypeCompte.COURANT, new TreeMap<>());
    }

    private static Operation operation(final long id, final TypeTransaction type,
                                       final long idNature, final BigDecimal montant,
                                       final UUID virement) {
        return new Operation(id, COMPTE_ID, idNature, "op", montant, type,
                TypeFrequence.UNIQUE, 1, LocalDate.of(2025, 1, 1), null, virement);
    }

    @Test
    void calculerResumeAnnuelCompte_exclutVirementsDesRecettesEtDepenses() {
        final Compte compte = compteSansInterets(new BigDecimal("1000.00"));
        final LocalDate debutAnnee = LocalDate.of(2025, 1, 1);
        final LocalDate finAnnee = LocalDate.of(2025, 12, 31);
        final UUID virementId = UUID.randomUUID();

        when(jfxMetierInterface.recupererCompte(COMPTE_ID)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, finAnnee, Optional.of(Boolean.FALSE))).thenReturn(Optional.empty());
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, debutAnnee, Optional.of(Boolean.TRUE))).thenReturn(Optional.empty());
        when(jfxMetierInterface.recupererOperationsADate(COMPTE_ID, LocalDate.of(2025, 4, 5)))
                .thenReturn(List.of(
                        operation(1L, TypeTransaction.RECETTE,
                                ConfigurationFinancesService.ID_VIREMENT_OPERATION,
                                new BigDecimal("300.00"), virementId),
                        operation(2L, TypeTransaction.DEPENSE,
                                ConfigurationFinancesService.ID_VIREMENT_OPERATION,
                                new BigDecimal("120.00"), virementId),
                        operation(3L, TypeTransaction.DEPENSE, NATURE_COURANTE,
                                new BigDecimal("50.00"), null)));

        final ResumeAnnuelCompte resume =
                service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));

        assertThat(resume.recettes()).isEqualByComparingTo("0.00");
        assertThat(resume.depenses()).isEqualByComparingTo("50.00");
    }

    @Test
    void calculerResumeAnnuelCompte_avecPerequationManuelle_calculeDeltaEtMetEnCache() {
        final Compte compte = compteSansInterets(BigDecimal.ZERO);
        final LocalDate debutAnnee = LocalDate.of(2025, 1, 1);
        final LocalDate finAnnee = LocalDate.of(2025, 12, 31);
        final LocalDate datePereq = LocalDate.of(2025, 6, 1);
        final Perequation pereqAuto = new Perequation(
                1L, COMPTE_ID, LocalDate.of(2024, 12, 31), new BigDecimal("1000.00"),
                "Auto", TypeTransaction.PEREQUATION, true);
        final Perequation pereqManuelle = new Perequation(
                2L, COMPTE_ID, datePereq, new BigDecimal("1350.00"),
                "Manuel", TypeTransaction.PEREQUATION, false);

        when(jfxMetierInterface.recupererCompte(COMPTE_ID)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, finAnnee, Optional.of(Boolean.FALSE)))
                .thenReturn(Optional.of(pereqManuelle));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, debutAnnee, Optional.of(Boolean.TRUE)))
                .thenReturn(Optional.of(pereqAuto));
        when(jfxMetierInterface.recupererOperationsADate(COMPTE_ID, LocalDate.of(2025, 2, 1)))
                .thenReturn(List.of(operation(1L, TypeTransaction.RECETTE, NATURE_COURANTE,
                        new BigDecimal("200.00"), null)));
        // Opération après datePereq : ne doit pas modifier soldeSansPerequation
        when(jfxMetierInterface.recupererOperationsADate(COMPTE_ID, LocalDate.of(2025, 9, 1)))
                .thenReturn(List.of(operation(2L, TypeTransaction.RECETTE, NATURE_COURANTE,
                        new BigDecimal("900.00"), null)));

        final ResumeAnnuelCompte premierAppel =
                service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));
        final ResumeAnnuelCompte secondAppel =
                service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));

        assertThat(premierAppel.dateReference()).isEqualTo(datePereq);
        assertThat(premierAppel.recettes()).isEqualByComparingTo("1100.00");
        assertThat(premierAppel.delta()).isEqualByComparingTo("150.00");
        assertThat(secondAppel).isSameAs(premierAppel);
        verify(jfxMetierInterface, times(1)).recupererCompte(COMPTE_ID);
    }

    @Test
    void calculerResumeAnnuelCompte_avecTaux_ajouteInteretsQuinzaineAuxRecettes() {
        final TreeMap<LocalDate, TauxInteret> taux = new TreeMap<>();
        taux.put(LocalDate.of(2025, 1, 1),
                new TauxInteret(1L, COMPTE_ID, LocalDate.of(2025, 1, 1), new BigDecimal("2.4")));
        final Compte compte = new Compte(
                COMPTE_ID, "Livret", new BigDecimal("24000.00"), LocalDate.of(2020, 1, 1),
                TypeCompte.LIVRET, taux);
        final LocalDate debutAnnee = LocalDate.of(2025, 1, 1);
        final LocalDate finAnnee = LocalDate.of(2025, 12, 31);

        when(jfxMetierInterface.recupererCompte(COMPTE_ID)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, finAnnee, Optional.of(Boolean.FALSE))).thenReturn(Optional.empty());
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, debutAnnee, Optional.of(Boolean.TRUE))).thenReturn(Optional.empty());

        final ResumeAnnuelCompte resume =
                service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));

        // 24 quinzaines * (24000 * 0.024 / 24 = 24.00) = 576.00
        assertThat(resume.recettes()).isEqualByComparingTo("576.00");
        assertThat(resume.depenses()).isEqualByComparingTo("0.00");
    }

    @Test
    void invalideDeltaCompte_avantDateReference_nInvalidePasLeDelta() {
        final Compte compte = compteSansInterets(BigDecimal.ZERO);
        final LocalDate debutAnnee = LocalDate.of(2025, 1, 1);
        final LocalDate finAnnee = LocalDate.of(2025, 12, 31);
        final Perequation pereqManuelle = new Perequation(
                1L, COMPTE_ID, LocalDate.of(2025, 6, 1), BigDecimal.ZERO,
                "Manuel", TypeTransaction.PEREQUATION, false);

        when(jfxMetierInterface.recupererCompte(COMPTE_ID)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, finAnnee, Optional.of(Boolean.FALSE)))
                .thenReturn(Optional.of(pereqManuelle));
        when(jfxMetierInterface.dernierPerequationAvantDate(
                COMPTE_ID, debutAnnee, Optional.of(Boolean.TRUE))).thenReturn(Optional.empty());

        service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));
        service.invalideDeltaCompte(COMPTE_ID, LocalDate.of(2025, 6, 2));
        service.calculerResumeAnnuelCompte(COMPTE_ID, LocalDate.of(2025, 1, 1));

        verify(jfxMetierInterface, times(1)).recupererCompte(COMPTE_ID);
        verify(jfxMetierInterface, never()).recupererCompte(999L);
    }
}