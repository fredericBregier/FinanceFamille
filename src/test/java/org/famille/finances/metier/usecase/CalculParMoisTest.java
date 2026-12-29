package org.famille.finances.metier.usecase;

import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalculParMoisTest {

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    private CalculParMois calculParMois;

    @BeforeEach
    void setUp() {
        calculParMois = new CalculParMois(new Interet(), jfxMetierInterface);
    }

    @Test
    void appliquerInterets_empruntPositifRetourneZero() {
        final Compte emprunt =
                new Compte(1L, "Prêt", new BigDecimal("-1000.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.EMPRUNT, new TreeMap<>());

        final BigDecimal interet = calculParMois.appliquerInterets(emprunt, new BigDecimal("10.00"),
                LocalDate.of(2025, 1, 1));

        assertThat(interet).isEqualByComparingTo("0.00");
    }

    @Test
    void prechargerPlage_etGenererListeOperationsMois_nExecuteAucuneRequeteDansLaBoucle() {
        final Compte compte =
                new Compte(1L, "Courant", new BigDecimal("1000.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>());
        final LocalDate debut = LocalDate.of(2025, 1, 1);
        final LocalDate fin = LocalDate.of(2025, 1, 31);
        final Operation loyer = new Operation(10L, 1L, 1L, "Loyer", new BigDecimal("500.00"),
                TypeTransaction.DEPENSE, TypeFrequence.MENSUEL, 1, debut, null, null);
        final Perequation pereq = new Perequation(1L, 1L, debut, new BigDecimal("1000.00"), "Init",
                TypeTransaction.PEREQUATION, true);

        when(jfxMetierInterface.recupererCompte(1L)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.recupererOperationsPlage(1L, debut, fin)).thenReturn(
                List.of(loyer));
        when(jfxMetierInterface.listerPerequationsPlage(1L, debut, fin)).thenReturn(List.of(pereq));

        final CalculParMois.DonneesPlagePrechargees precharge =
                calculParMois.prechargerPlage(1L, debut, fin);
        final List<OperationAffichage> ops =
                calculParMois.genererListeOperationsMois(precharge, debut, pereq);

        assertThat(ops).isNotEmpty();
        assertThat(ops.stream().anyMatch(o -> "Loyer".equals(o.label()))).isTrue();
    }

    @Test
    void calculDesInterets_calculeEtPersisteInteretSurQuinzaine() {
        final Compte livret =
                new Compte(2L, "Livret", new BigDecimal("1000.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.LIVRET, new TreeMap<>(Map.of(LocalDate.of(2025, 1, 1),
                        new TauxInteret(1L, 2L, LocalDate.of(2025, 1, 1),
                                new BigDecimal("24.00")))));
        final LocalDate q1 = LocalDate.of(2025, 1, 1);

        when(jfxMetierInterface.interetADate(2L, q1)).thenReturn(Optional.empty());
        when(jfxMetierInterface.creerPerequationOuInteret(any(Perequation.class))).thenAnswer(
                inv -> {
                    final Perequation p = inv.getArgument(0);
                    return new Perequation(99L, p.idCompte(), p.date(), p.montantReel(),
                            p.libelle(), p.type(), p.isAutomatique());
                });

        final BigDecimal solde =
                calculParMois.calculDesInterets(livret, q1, null, new BigDecimal("100.00"));

        assertThat(solde).isEqualByComparingTo("101.00");
    }

    @Test
    void dernierPerequation_compteInexistant_leveException() {
        when(jfxMetierInterface.recupererCompte(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calculParMois.dernierPerequation(LocalDate.of(2025, 3, 1),
                999L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dernierPerequation_sansExistant_creePerequationsIntermediaires() {
        final LocalDate debutCompte = LocalDate.of(2025, 1, 1);
        final Compte compte = new Compte(1L, "Courant", new BigDecimal("1000.00"), debutCompte,
                TypeCompte.COURANT, new TreeMap<>());
        final LocalDate limite = LocalDate.of(2025, 3, 15);

        when(jfxMetierInterface.recupererCompte(1L)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(1L, LocalDate.of(2025, 3, 1),
                Optional.empty())).thenReturn(Optional.empty());
        when(jfxMetierInterface.recupererOperationsADate(anyLong(), any())).thenReturn(List.of());
        when(jfxMetierInterface.recupererPerequationADate(anyLong(), any())).thenReturn(
                Optional.empty());
        when(jfxMetierInterface.creerPerequationOuInteret(any(Perequation.class))).thenAnswer(
                inv -> inv.getArgument(0));

        final Perequation res = calculParMois.dernierPerequation(limite, 1L);

        assertThat(res.date()).isEqualTo(LocalDate.of(2025, 3, 1));
        assertThat(res.isAutomatique()).isTrue();
        verify(jfxMetierInterface).supprimerInteretsEtPerequationsDuLendemain(1L, debutCompte);
        verify(jfxMetierInterface, times(2)).creerPerequationOuInteret(any(Perequation.class));
    }

    @Test
    void operationsParJourParCompte_perequationManuellePuisRecetteEtDepense() {
        final LocalDate jour = LocalDate.of(2025, 4, 10);
        final Compte compte = new Compte(1L, "Courant", BigDecimal.ZERO, LocalDate.of(2025, 1, 1),
                TypeCompte.COURANT, new TreeMap<>());
        final Perequation manuelle =
                new Perequation(5L, 1L, jour, new BigDecimal("500.00"), "Pointage",
                        TypeTransaction.PEREQUATION, false);
        final Operation recette = new Operation(2L, 1L, 1L, "Salaire", new BigDecimal("100.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, jour, null, null);
        final Operation depense = new Operation(1L, 1L, 2L, "Courses", new BigDecimal("40.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1, jour, null, null);

        when(jfxMetierInterface.recupererOperationsADate(1L, jour)).thenReturn(
                List.of(recette, depense));
        when(jfxMetierInterface.recupererPerequationADate(1L, jour)).thenReturn(
                Optional.of(manuelle));

        final List<OperationAffichage> affichages = new java.util.ArrayList<>();
        final BigDecimal solde =
                calculParMois.operationsParJourParCompte(compte, jour, new BigDecimal("999.00"),
                        affichages);

        assertThat(solde).isEqualByComparingTo("560.00");
        assertThat(affichages).hasSize(3);
    }

    @Test
    void dernierPerequation_avecExistantPlusAncien_rattrapeMoisEtIgnoreAutoSurJour() {
        final LocalDate debut = LocalDate.of(2025, 1, 1);
        final LocalDate limite = LocalDate.of(2025, 2, 10);
        final Compte compte = new Compte(1L, "Courant", BigDecimal.ZERO, debut, TypeCompte.COURANT,
                new TreeMap<>());
        final Perequation existant =
                new Perequation(1L, 1L, debut, new BigDecimal("500.00"), "Init",
                        TypeTransaction.PEREQUATION, true);

        when(jfxMetierInterface.recupererCompte(1L)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.dernierPerequationAvantDate(1L, LocalDate.of(2025, 2, 1),
                Optional.empty())).thenReturn(Optional.of(existant));
        when(jfxMetierInterface.recupererOperationsADate(anyLong(), any())).thenReturn(List.of());
        when(jfxMetierInterface.recupererPerequationADate(anyLong(), any())).thenReturn(
                Optional.of(existant));
        when(jfxMetierInterface.creerPerequationOuInteret(any(Perequation.class))).thenAnswer(
                inv -> inv.getArgument(0));

        final Perequation res = calculParMois.dernierPerequation(limite, 1L);

        assertThat(res.date()).isEqualTo(LocalDate.of(2025, 2, 1));
        assertThat(calculParMois.calculSoldeAvantDate(compte, LocalDate.of(2025, 1, 5),
                existant)).isEqualByComparingTo("500.00");
    }

    @Test
    void calculDesInterets_siDejaPresent_neRecreePas() {
        final LocalDate q1 = LocalDate.of(2025, 1, 1);
        final Compte livret =
                new Compte(2L, "Livret", new BigDecimal("1000.00"), q1, TypeCompte.LIVRET,
                        new TreeMap<>(
                                Map.of(q1, new TauxInteret(1L, 2L, q1, new BigDecimal("20.00")))));
        final Perequation existant =
                new Perequation(7L, 2L, q1, new BigDecimal("2.50"), CalculParMois.INTERETS,
                        TypeTransaction.INTERET, true);

        when(jfxMetierInterface.interetADate(2L, q1)).thenReturn(Optional.of(existant));

        final BigDecimal solde =
                calculParMois.calculDesInterets(livret, q1, null, new BigDecimal("100.00"));

        assertThat(solde).isEqualByComparingTo("100.83");
        verify(jfxMetierInterface, never()).creerPerequationOuInteret(any());
    }

    @Test
    void genererListeOperationsPourNature_perequationsInteretsEtOperations() {
        final LocalDate d1 = LocalDate.of(2025, 1, 1);
        final LocalDate d2 = LocalDate.of(2025, 1, 31);
        final Perequation p =
                new Perequation(1L, 1L, d1, BigDecimal.TEN, "P", TypeTransaction.PEREQUATION,
                        false);
        final Perequation i =
                new Perequation(2L, 1L, d1, BigDecimal.ONE, "I", TypeTransaction.INTERET, false);
        final Operation op =
                new Operation(3L, 1L, 10L, "Loyer", BigDecimal.TEN, TypeTransaction.DEPENSE,
                        TypeFrequence.UNIQUE, 1, d1, null, null);

        when(jfxMetierInterface.listerPerequationsPourNature(
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION, d1, d2)).thenReturn(
                List.of(p));
        when(jfxMetierInterface.listerPerequationsPourNature(
                ConfigurationFinancesService.ID_INTERETS_OPERATION, d1, d2)).thenReturn(List.of(i));
        when(jfxMetierInterface.listerOperationsPourNature(10L, d1, d2)).thenReturn(List.of(op));

        when(jfxMetierInterface.listerPerequationsPourNature(
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION)).thenReturn(List.of(p));
        when(jfxMetierInterface.listerPerequationsPourNature(
                ConfigurationFinancesService.ID_INTERETS_OPERATION)).thenReturn(List.of(i));
        when(jfxMetierInterface.listerOperationsPourNature(10L)).thenReturn(List.of(op));

        assertThat(calculParMois.genererListeOperationsPourNature(
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION, d1, d2)).hasSize(1);
        assertThat(calculParMois.genererListeOperationsPourNature(
                ConfigurationFinancesService.ID_INTERETS_OPERATION, d1, d2)).hasSize(1);
        assertThat(calculParMois.genererListeOperationsPourNature(10L, d1, d2)).hasSize(1);

        assertThat(calculParMois.genererListeOperationsPourNature(
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION)).hasSize(1);
        assertThat(calculParMois.genererListeOperationsPourNature(
                ConfigurationFinancesService.ID_INTERETS_OPERATION)).hasSize(1);
        assertThat(calculParMois.genererListeOperationsPourNature(10L)).hasSize(1);
    }

    @Test
    void appliquerLesOperations_perequationRemplaceLeSolde() {
        final LocalDate d1 = LocalDate.of(2025, 1, 5);
        final Operation opPereq = new Operation(9L, 1L, 2L, "Pointage", new BigDecimal("420.00"),
                TypeTransaction.PEREQUATION, TypeFrequence.UNIQUE, 1, d1, null, null);

        final BigDecimal solde =
                calculParMois.appliquerLesOperations(d1, new ArrayList<>(), List.of(opPereq),
                        new BigDecimal("100.00"));

        assertThat(solde).isEqualByComparingTo("420.00");
    }

    @Test
    void genererListeOperationsMois_precharge_gereSuppressionEtNoSuchElementEtCache() {
        final LocalDate d1 = LocalDate.of(2025, 1, 1);
        final LocalDate d2 = LocalDate.of(2025, 1, 2);
        final Compte compte =
                new Compte(1L, "Livret", new BigDecimal("1000.00"), d1, TypeCompte.LIVRET,
                        new TreeMap<>(
                                Map.of(d1, new TauxInteret(1L, 1L, d1, new BigDecimal("12.00")))));

        final Perequation interetExistant =
                new Perequation(5L, 1L, d1, new BigDecimal("99.00"), CalculParMois.INTERETS,
                        TypeTransaction.INTERET, true);
        final Map<LocalDate, Perequation> interetsCache = new HashMap<>();
        interetsCache.put(d1, interetExistant);
        interetsCache.put(d2, interetExistant);
        final Map<LocalDate, Perequation> perequationsCache = new HashMap<>();
        perequationsCache.put(d2,
                new Perequation(6L, 1L, d2, BigDecimal.TEN, "P", TypeTransaction.PEREQUATION,
                        true));

        final var precharge =
                new CalculParMois.DonneesPlagePrechargees(compte, perequationsCache, interetsCache,
                        new HashMap<>(), List.of());
        final Perequation pereqAvant =
                new Perequation(1L, 1L, d1, new BigDecimal("1000.00"), "Init",
                        TypeTransaction.PEREQUATION, true);

        doThrow(new NoSuchElementException()).when(jfxMetierInterface)
                .mettreAJourPerequationOuInteret(any());
        when(jfxMetierInterface.creerPerequationOuInteret(any())).thenAnswer(
                inv -> inv.getArgument(0));

        final List<OperationAffichage> ops =
                calculParMois.genererListeOperationsMois(precharge, d1, pereqAvant);

        assertThat(ops).isNotEmpty();
        verify(jfxMetierInterface).mettreAJourPerequationOuInteret(any());
        verify(jfxMetierInterface, times(2)).creerPerequationOuInteret(any());
    }
}
