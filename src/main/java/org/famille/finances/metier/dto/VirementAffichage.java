package org.famille.finances.metier.dto;

public record VirementAffichage(OperationAffichage operationAffichage, long id_compte_cible) {
    public Operation transformeOperation() {
        return new Operation(operationAffichage.id(), operationAffichage.id_compte(),
                operationAffichage.id_nature(), operationAffichage.label(),
                operationAffichage.montant(), operationAffichage.typeTransaction(),
                operationAffichage.typeFrequence(), operationAffichage.frequence(),
                operationAffichage.debut(), operationAffichage.fin(),
                operationAffichage.virement());
    }

    public Operation transformeOperationCible() {
        return new Operation(operationAffichage.id(), id_compte_cible,
                operationAffichage.id_nature(), operationAffichage.label(),
                operationAffichage.montant().negate(),
                operationAffichage.typeTransaction().equals(TypeTransaction.DEPENSE) ?
                        TypeTransaction.RECETTE : TypeTransaction.DEPENSE,
                operationAffichage.typeFrequence(), operationAffichage.frequence(),
                operationAffichage.debut(), operationAffichage.fin(),
                operationAffichage.virement());
    }
}
