package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.util.List;

import static org.famille.finances.application.OutilsJfx.ID_EMPTY;

@ApplicationScoped
public class VirementService {
    private final JfxMetierInterface jfxMetierInterface;
    private final CalculDeltaAjustement calculDeltaAjustement;

    public VirementService(final JfxMetierInterface jfxMetierInterface,
                           final CalculDeltaAjustement calculDeltaAjustement) {
        this.jfxMetierInterface = jfxMetierInterface;
        this.calculDeltaAjustement = calculDeltaAjustement;
    }

    public Operation creerVirement(final OperationAffichage creation,
                                            final long idCompteCible) {
        if (creation.id_compte() == idCompteCible) {
            throw new IllegalArgumentException("Le compte source ne peut pas être le même que le " +
                    "compte cible");
        }
        final Operation source = creation.transformeOperation();
        final Operation destination = new Operation(ID_EMPTY, idCompteCible,
                source.id_nature(), source.label(), source.montant().negate(),
                source.typeTransaction().equals(TypeTransaction.DEPENSE) ?
                        TypeTransaction.RECETTE : TypeTransaction.DEPENSE,
                source.typeFrequence(), source.frequence(), source.debut(), source.fin(),
                source.uuid());
        final Operation sourceFinale = jfxMetierInterface.creerOperation(source);
        final Operation destinationFinale = jfxMetierInterface.creerOperation(destination);
        jfxMetierInterface.supprimerPerequationsOuInterets(sourceFinale.id_compte(),
                sourceFinale.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(destinationFinale.id_compte(),
                destinationFinale.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(sourceFinale.id_compte(), sourceFinale.debut());
        calculDeltaAjustement.invalideDeltaCompte(destinationFinale.id_compte(),
                destinationFinale.debut());
        return sourceFinale;
    }

    public Operation modifierVirement(final OperationAffichage modifie,
                                               final long idCompteCible) {
        if (modifie.id_compte() == idCompteCible) {
            throw new IllegalArgumentException("Le compte source ne peut pas être le même que le " +
                    "compte cible");
        }
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(modifie.uuid());
        if (operationsOriginaux.size() != 2) {
            throw new IllegalArgumentException("Le virement n'a pas été retrouvé");
        }
        final Operation first = operationsOriginaux.getFirst();
        final Operation second = operationsOriginaux.getLast();
        final long idAncien = first.id() == modifie.id() ? second.id() : first.id();
        final Operation source = modifie.transformeOperation();
        final Operation destination = new Operation(idAncien, idCompteCible,
                source.id_nature(), source.label(), source.montant().negate(),
                source.typeTransaction().equals(TypeTransaction.DEPENSE) ?
                        TypeTransaction.RECETTE : TypeTransaction.DEPENSE,
                source.typeFrequence(), source.frequence(), source.debut(), source.fin(),
                source.uuid());
        jfxMetierInterface.mettreAJourOperation(source);
        jfxMetierInterface.mettreAJourOperation(destination);
        jfxMetierInterface.supprimerPerequationsOuInterets(source.id_compte(),
                source.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(destination.id_compte(),
                destination.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(first.id_compte(),
                first.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(second.id_compte(),
                second.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(source.id_compte(), source.debut());
        calculDeltaAjustement.invalideDeltaCompte(destination.id_compte(), destination.debut());
        calculDeltaAjustement.invalideDeltaCompte(first.id_compte(), first.debut());
        calculDeltaAjustement.invalideDeltaCompte(second.id_compte(), second.debut());
        return source;
    }

    public void supprimerVirement(final OperationAffichage supprimer) {
        final List<Operation> operationsOriginaux =
                jfxMetierInterface.recupereVirement(supprimer.uuid());
        if (operationsOriginaux.size() != 2) {
            throw new IllegalArgumentException("Le virement n'a pas été retrouvé");
        }
        final Operation first = operationsOriginaux.getFirst();
        final Operation second = operationsOriginaux.getLast();
        jfxMetierInterface.supprimerOperation(first.id());
        jfxMetierInterface.supprimerOperation(second.id());
        jfxMetierInterface.supprimerPerequationsOuInterets(first.id_compte(),
                first.debut().plusDays(1));
        jfxMetierInterface.supprimerPerequationsOuInterets(second.id_compte(),
                second.debut().plusDays(1));
        calculDeltaAjustement.invalideDeltaCompte(first.id_compte(), first.debut());
        calculDeltaAjustement.invalideDeltaCompte(second.id_compte(), second.debut());
    }
}
