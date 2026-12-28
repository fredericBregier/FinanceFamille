package org.famille.finances.metier.usecase;

import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.dto.VirementAffichage;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirementServiceTest {

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    @Mock
    private CalculDeltaAjustement calculDeltaAjustement;

    private VirementService virementService;

    @BeforeEach
    void setUp() {
        virementService = new VirementService(jfxMetierInterface, calculDeltaAjustement);
    }

    @Test
    void creerVirement_creeDeuxOperationsSourceEtDestinationEtInvalideCache() {
        final LocalDate d = LocalDate.of(2025, 1, 15);
        final UUID virementId = UUID.randomUUID();
        final OperationAffichage op = new OperationAffichage(
                0L, 1L, 4L, "Virement épargne", new BigDecimal("200.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, virementId);

        when(jfxMetierInterface.creerOperation(any(Operation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        final Operation cree = virementService.creerVirement(op, 2L);

        assertThat(cree).isNotNull();
        assertThat(cree.virement()).isEqualTo(virementId);
        verify(jfxMetierInterface, times(2)).creerOperation(any(Operation.class));
        verify(jfxMetierInterface).supprimerPerequationsOuInterets(1L, d.plusDays(1));
        verify(jfxMetierInterface).supprimerPerequationsOuInterets(2L, d.plusDays(1));
        verify(calculDeltaAjustement).invalideDeltaCompte(1L, d);
        verify(calculDeltaAjustement).invalideDeltaCompte(2L, d);
    }

    @Test
    void creerVirement_memeCompte_rejette() {
        final LocalDate d = LocalDate.of(2025, 1, 15);
        final OperationAffichage op = new OperationAffichage(
                0L, 1L, 4L, "Virement", new BigDecimal("200.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, UUID.randomUUID());

        assertThatThrownBy(() -> virementService.creerVirement(op, 1L))
                .isInstanceOf(IllegalArgumentException.class);
        verify(jfxMetierInterface, never()).creerOperation(any());
    }

    @Test
    void recupererVirement_retourneSourceEtDestinationQuelqueSoitLOrdre() {
        final LocalDate d = LocalDate.of(2025, 2, 10);
        final UUID uuid = UUID.randomUUID();
        final Operation recette = new Operation(11L, 2L, 4L, "Vir", new BigDecimal("150.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, d, null, uuid);
        final Operation depense = new Operation(12L, 1L, 4L, "Vir", new BigDecimal("150.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1, d, null, uuid);

        when(jfxMetierInterface.recupereVirement(uuid)).thenReturn(List.of(recette, depense));

        final OperationAffichage ref = new OperationAffichage(
                11L, 2L, 4L, "Vir", new BigDecimal("150.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, d, 1, d, null, uuid);
        final VirementAffichage res = virementService.recupererVirement(ref);

        assertThat(res.operationAffichage().id()).isEqualTo(12L);
        assertThat(res.operationAffichage().idCompte()).isEqualTo(1L);
        assertThat(res.idCompteCible()).isEqualTo(2L);
    }

    @Test
    void recupererVirement_introuvable_leveException() {
        final UUID uuid = UUID.randomUUID();
        when(jfxMetierInterface.recupereVirement(uuid)).thenReturn(List.of());

        final LocalDate d = LocalDate.of(2025, 2, 10);
        final OperationAffichage ref = new OperationAffichage(
                11L, 2L, 4L, "Vir", new BigDecimal("150.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, d, 1, d, null, uuid);

        assertThatThrownBy(() -> virementService.recupererVirement(ref))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void modifierVirement_metAJourLesDeuxOperationsEtInvalideAnciensEtNouveauxComptes() {
        final LocalDate dAncien = LocalDate.of(2025, 1, 5);
        final LocalDate dNouveau = LocalDate.of(2025, 1, 20);
        final UUID uuid = UUID.randomUUID();
        final Operation first = new Operation(10L, 1L, 4L, "Vir", new BigDecimal("100.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1, dAncien, null, uuid);
        final Operation second = new Operation(20L, 2L, 4L, "Vir", new BigDecimal("100.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, dAncien, null, uuid);
        when(jfxMetierInterface.recupereVirement(uuid)).thenReturn(List.of(first, second));

        final OperationAffichage modifie = new OperationAffichage(
                10L, 1L, 4L, "Vir maj", new BigDecimal("120.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, dNouveau, 1, dNouveau, null, uuid);

        final Operation res = virementService.modifierVirement(modifie, 3L);

        assertThat(res.id()).isEqualTo(10L);
        verify(jfxMetierInterface, times(2)).mettreAJourOperation(any(Operation.class));
        verify(calculDeltaAjustement).invalideDeltaCompte(1L, dNouveau);
        verify(calculDeltaAjustement).invalideDeltaCompte(3L, dNouveau);
        verify(calculDeltaAjustement).invalideDeltaCompte(1L, dAncien);
        verify(calculDeltaAjustement).invalideDeltaCompte(2L, dAncien);
    }

    @Test
    void supprimerVirement_supprimeLesDeuxOperations() {
        final LocalDate d = LocalDate.of(2025, 3, 1);
        final UUID uuid = UUID.randomUUID();
        final Operation first = new Operation(10L, 1L, 4L, "Vir", new BigDecimal("100.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1, d, null, uuid);
        final Operation second = new Operation(20L, 2L, 4L, "Vir", new BigDecimal("100.00"),
                TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, d, null, uuid);
        when(jfxMetierInterface.recupereVirement(uuid)).thenReturn(List.of(first, second));

        final OperationAffichage ref = new OperationAffichage(
                10L, 1L, 4L, "Vir", new BigDecimal("100.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, uuid);
        virementService.supprimerVirement(ref);

        verify(jfxMetierInterface).supprimerOperation(10L);
        verify(jfxMetierInterface).supprimerOperation(20L);
        verify(calculDeltaAjustement).invalideDeltaCompte(1L, d);
        verify(calculDeltaAjustement).invalideDeltaCompte(2L, d);
    }

    @Test
    void supprimerVirementIsole_listeVideAvecIdEmpty_neSupprimePasDOperation() {
        final LocalDate d = LocalDate.of(2025, 1, 15);
        final UUID uuid = UUID.randomUUID();
        when(jfxMetierInterface.recupereVirement(uuid)).thenReturn(List.of());

        final OperationAffichage op = new OperationAffichage(
                OutilsJfx.ID_EMPTY, 1L, 4L, "Virement", new BigDecimal("100.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, uuid);

        virementService.supprimerVirementIsole(op);

        verify(jfxMetierInterface, never()).supprimerOperation(any(Long.class));
        verify(calculDeltaAjustement).invalideDeltaCompte(1L, d);
    }
}