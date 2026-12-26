package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.dto.VirementAffichage;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.util.List;

import static org.famille.finances.application.transverse.OutilsJfx.ID_EMPTY;

@ApplicationScoped
public class VirementService {
    private final JfxMetierInterface jfxMetierInterface;
    private final CalculDeltaAjustement calculDeltaAjustement;

    public VirementService(final JfxMetierInterface jfxMetierInterface,
                           final CalculDeltaAjustement calculDeltaAjustement) {
        this.jfxMetierInterface = jfxMetierInterface;
        this.calculDeltaAjustement = calculDeltaAjustement;
    }

    public VirementAffichage recupererVirement(final OperationAffichage operationAffichage) {
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(operationAffichage.virement());
        if (operationsOriginaux.size() != 2) {
            throw new IllegalArgumentException("Le virement n'a pas été retrouvé");
        }
        final Operation first = operationsOriginaux.getFirst();
        final Operation second = operationsOriginaux.getLast();
        if (first.typeTransaction().equals(TypeTransaction.DEPENSE)) {
            return new VirementAffichage(first.transforme(first.debut()), second.idCompte());
        } else {
            return new VirementAffichage(second.transforme(first.debut()), first.idCompte());
        }
    }

    @Transactional
    public Operation creerVirement(final OperationAffichage creation, final long idCompteCible) {
        if (creation.idCompte() == idCompteCible) {
            throw new IllegalArgumentException(
                    "Le compte source ne peut pas être le même que le " + "compte cible");
        }
        final Operation source = creation.transformeOperation();
        final Operation destination =
                new Operation(ID_EMPTY, idCompteCible, source.idNature(), source.label(),
                        source.montant(), source.typeTransaction().equals(TypeTransaction.DEPENSE) ?
                        TypeTransaction.RECETTE : TypeTransaction.DEPENSE, source.typeFrequence(),
                        source.frequence(), source.debut(), source.fin(), source.virement());
        final Operation sourceFinale = jfxMetierInterface.creerOperation(source);
        final Operation destinationFinale = jfxMetierInterface.creerOperation(destination);
        jfxMetierInterface.supprimerPerequationsOuInterets(sourceFinale.idCompte(),
                sourceFinale.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(destinationFinale.idCompte(),
                destinationFinale.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(sourceFinale.idCompte(), sourceFinale.debut());
        calculDeltaAjustement.invalideDeltaCompte(destinationFinale.idCompte(),
                destinationFinale.debut());
        return sourceFinale;
    }

    @Transactional
    public Operation modifierVirement(final OperationAffichage modifie, final long idCompteCible) {
        if (modifie.idCompte() == idCompteCible) {
            throw new IllegalArgumentException(
                    "Le compte source ne peut pas être le même que le " + "compte cible");
        }
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(modifie.virement());
        if (operationsOriginaux.size() != 2) {
            throw new IllegalArgumentException("Le virement n'a pas été retrouvé");
        }
        final Operation first = operationsOriginaux.getFirst();
        final Operation second = operationsOriginaux.getLast();
        final long idAncien = first.id() == modifie.id() ? second.id() : first.id();
        final Operation source = modifie.transformeOperation();
        final Operation destination =
                new Operation(idAncien, idCompteCible, source.idNature(), source.label(),
                        source.montant(), source.typeTransaction().equals(TypeTransaction.DEPENSE) ?
                        TypeTransaction.RECETTE : TypeTransaction.DEPENSE, source.typeFrequence(),
                        source.frequence(), source.debut(), source.fin(), source.virement());
        jfxMetierInterface.mettreAJourOperation(source);
        jfxMetierInterface.mettreAJourOperation(destination);
        jfxMetierInterface.supprimerPerequationsOuInterets(source.idCompte(),
                source.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(destination.idCompte(),
                destination.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(first.idCompte(),
                first.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(second.idCompte(),
                second.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(source.idCompte(), source.debut());
        calculDeltaAjustement.invalideDeltaCompte(destination.idCompte(), destination.debut());
        calculDeltaAjustement.invalideDeltaCompte(first.idCompte(), first.debut());
        calculDeltaAjustement.invalideDeltaCompte(second.idCompte(), second.debut());
        return source;
    }

    @Transactional
    public void supprimerVirement(final OperationAffichage supprimer) {
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(supprimer.virement());
        if (operationsOriginaux.size() != 2) {
            throw new IllegalArgumentException("Le virement n'a pas été retrouvé");
        }
        final Operation first = operationsOriginaux.getFirst();
        final Operation second = operationsOriginaux.getLast();
        jfxMetierInterface.supprimerOperation(first.id());
        jfxMetierInterface.supprimerOperation(second.id());
        jfxMetierInterface.supprimerPerequationsOuInterets(first.idCompte(),
                first.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(second.idCompte(),
                second.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(first.idCompte(), first.debut());
        calculDeltaAjustement.invalideDeltaCompte(second.idCompte(), second.debut());
    }

    @Transactional
    public void supprimerVirementIsole(final OperationAffichage supprimer) {
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(supprimer.virement());
        if (operationsOriginaux.isEmpty()) {
            if (supprimer.id() != ID_EMPTY) {
                jfxMetierInterface.supprimerOperation(supprimer.id());
            }
        } else {
            for (final Operation op : operationsOriginaux) {
                jfxMetierInterface.supprimerOperation(op.id());
                jfxMetierInterface.supprimerPerequationsOuInterets(op.idCompte(),
                        op.debut().plusDays(1));
                calculDeltaAjustement.invalideDeltaCompte(op.idCompte(), op.debut());
            }
        }
        jfxMetierInterface.supprimerPerequationsOuInterets(supprimer.idCompte(),
                supprimer.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(supprimer.idCompte(), supprimer.debut());
    }
}
