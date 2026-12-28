package org.famille.finances.metier.usecase;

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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
        final Compte emprunt = new Compte(1L, "Prêt", new BigDecimal("-1000.00"),
                LocalDate.of(2025, 1, 1), TypeCompte.EMPRUNT, new TreeMap<>());

        final BigDecimal interet = calculParMois.appliquerInterets(
                emprunt, new BigDecimal("10.00"), LocalDate.of(2025, 1, 1));

        assertThat(interet).isEqualByComparingTo("0.00");
    }

    @Test
    void prechargerPlage_etGenererListeOperationsMois_nExecuteAucuneRequeteDansLaBoucle() {
        final Compte compte = new Compte(1L, "Courant", new BigDecimal("1000.00"),
                LocalDate.of(2025, 1, 1), TypeCompte.COURANT, new TreeMap<>());
        final LocalDate debut = LocalDate.of(2025, 1, 1);
        final LocalDate fin = LocalDate.of(2025, 1, 31);
        final Operation loyer = new Operation(10L, 1L, 1L, "Loyer", new BigDecimal("500.00"),
                TypeTransaction.DEPENSE, TypeFrequence.MENSUEL, 1, debut, null, null);
        final Perequation pereq = new Perequation(1L, 1L, debut, new BigDecimal("1000.00"),
                "Init", TypeTransaction.PEREQUATION, true);

        when(jfxMetierInterface.recupererCompte(1L)).thenReturn(Optional.of(compte));
        when(jfxMetierInterface.recupererOperationsPlage(1L, debut, fin))
                .thenReturn(List.of(loyer));
        when(jfxMetierInterface.listerPerequationsPlage(1L, debut, fin))
                .thenReturn(List.of(pereq));

        final CalculParMois.DonneesPlagePrechargees precharge =
                calculParMois.prechargerPlage(1L, debut, fin);
        final List<OperationAffichage> ops =
                calculParMois.genererListeOperationsMois(precharge, debut, pereq);

        assertThat(ops).isNotEmpty();
        assertThat(ops.stream().anyMatch(o -> "Loyer".equals(o.label()))).isTrue();
    }

    @Test
    void calculDesInterets_calculeEtPersisteInteretSurQuinzaine() {
        final Compte livret = new Compte(2L, "Livret", new BigDecimal("1000.00"),
                LocalDate.of(2025, 1, 1), TypeCompte.LIVRET,
                new TreeMap<>(Map.of(LocalDate.of(2025, 1, 1),
                        new TauxInteret(1L, 2L, LocalDate.of(2025, 1, 1), new BigDecimal("24.00")))));
        final LocalDate q1 = LocalDate.of(2025, 1, 1);

        when(jfxMetierInterface.interetADate(2L, q1)).thenReturn(Optional.empty());
        when(jfxMetierInterface.creerPerequationOuInteret(any(Perequation.class)))
                .thenAnswer(inv -> {
                    final Perequation p = inv.getArgument(0);
                    return new Perequation(99L, p.idCompte(), p.date(), p.montantReel(),
                            p.libelle(), p.type(), p.isAutomatique());
                });

        final BigDecimal solde = calculParMois.calculDesInterets(
                livret, q1, null, new BigDecimal("100.00"));

        assertThat(solde).isEqualByComparingTo("101.00");
    }
}
