package org.famille.finances.metier.proxy;

import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.backend.compte.CompteRepository;
import org.famille.finances.backend.nature.NatureRepository;
import org.famille.finances.backend.operation.OperationRepository;
import org.famille.finances.backend.perequation.PerequationRepository;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JfxMetierInterfaceTest {

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private NatureRepository natureRepository;

    @Mock
    private PerequationRepository perequationRepository;

    @Mock
    private OperationRepository operationRepository;

    private JfxMetierInterface proxy;

    @BeforeEach
    void setUp() {
        proxy = new JfxMetierInterface(
                compteRepository, natureRepository, perequationRepository, operationRepository);
    }

    @Test
    void supprimerCompteEtDependances_supprimePerequationsOperationsEtCompte() {
        final Compte compte = new Compte(5L, "Livret", BigDecimal.TEN,
                LocalDate.of(2024, 1, 1), TypeCompte.LIVRET, new TreeMap<>());

        proxy.supprimerCompteEtDependances(compte);

        verify(perequationRepository).effacerPerequationsOuInterets(5L);
        verify(operationRepository).removeOperations(5L);
        verify(compteRepository).deleteCompte(compte);
    }

    @Test
    void mettreAJourCompte_creationEtMiseAJourAvecModifTaux_nettoieHistorique() {
        final LocalDate dateDebut = LocalDate.of(2024, 1, 1);
        final LocalDate modifTaux = LocalDate.of(2025, 3, 1);
        final Compte nouveau = new Compte(0L, "Courant", BigDecimal.ZERO,
                dateDebut, TypeCompte.COURANT, new TreeMap<>());
        final Compte existant = new Compte(2L, "Courant", BigDecimal.ONE,
                dateDebut, TypeCompte.COURANT, new TreeMap<>());
        when(compteRepository.creerCompte(nouveau)).thenReturn(existant);

        final Compte cree = proxy.mettreAJourCompte(null, nouveau, modifTaux);
        assertThat(cree.id()).isEqualTo(2L);
        verify(perequationRepository).effacerPerequationsOuInterets(2L, modifTaux.plusDays(1));
        verify(perequationRepository).effacerInterets(2L, modifTaux);

        proxy.mettreAJourCompte(existant, existant, null);
        verify(compteRepository).updateCompte(existant);
    }

    @Test
    void supprimerNatureEtDependances_purgeDatesMinParCompteEtSupprimeNature() {
        final Nature nature = new Nature(8L, "Courses");
        final Operation op1 = new Operation(1L, 1L, 8L, "A", BigDecimal.TEN,
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1,
                LocalDate.of(2025, 5, 10), null, null);
        final Operation op2 = new Operation(2L, 1L, 8L, "B", BigDecimal.TEN,
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1,
                LocalDate.of(2025, 2, 3), null, null);
        when(operationRepository.listerOperationsPourNature(8L)).thenReturn(List.of(op1, op2));

        proxy.supprimerNatureEtDependances(nature);

        verify(operationRepository).removeOperationsByNature(8L);
        verify(natureRepository).deleteNature(nature);
        verify(perequationRepository).effacerPerequationsOuInterets(1L, LocalDate.of(2025, 2, 3));
        verify(perequationRepository).effacerInterets(1L, LocalDate.of(2025, 2, 2));
    }

    @Test
    void mettteAJourOperationOuInsertion_etPerequation_gerentInsertionEtMaj() {
        final LocalDate d = LocalDate.of(2025, 4, 1);
        final OperationAffichage opNouvelle = new OperationAffichage(
                OutilsJfx.ID_EMPTY, 1L, 10L, "Loyer", new BigDecimal("800.00"),
                TypeTransaction.DEPENSE, TypeFrequence.MENSUEL, d, 1, d, null, null);
        when(operationRepository.creerOperation(any(Operation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        final OperationAffichage inseree = proxy.mettteAJourOperationOuInsertion(null, opNouvelle);
        assertThat(inseree).isNotNull();
        verify(perequationRepository).effacerPerequationsOuInterets(1L, d.plusDays(1));

        final Perequation pereq = new Perequation(
                3L, 1L, d, new BigDecimal("1500.00"), "Pointage",
                TypeTransaction.PEREQUATION, false);
        final OperationAffichage resPereq =
                proxy.mettteAJourOuInsertionPerequation(pereq.transformePerequation(), pereq);
        assertThat(resPereq).isNull();
        verify(perequationRepository).updatePerequationOuInteret(pereq);
    }

    @Test
    void forcerNettoyagePerequationsAutomatiques_parcourtTousLesComptes() {
        final Compte c1 = new Compte(1L, "A", BigDecimal.ZERO,
                LocalDate.of(2024, 6, 1), TypeCompte.COURANT, new TreeMap<>());
        final Compte c2 = new Compte(2L, "B", BigDecimal.ZERO,
                null, TypeCompte.LIVRET, new TreeMap<>());
        when(compteRepository.listerComptes()).thenReturn(List.of(c1, c2));

        proxy.forcerNettoyagePerequationsAutomatiques();

        verify(perequationRepository).effacerPerequationsOuInterets(1L, LocalDate.of(2024, 6, 1));
        verify(perequationRepository).effacerPerequationsOuInterets(2L, LocalDate.MIN.plusDays(1));
    }
}