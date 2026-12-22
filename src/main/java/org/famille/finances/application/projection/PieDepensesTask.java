package org.famille.finances.application.projection;

import io.quarkus.arc.Arc;
import io.quarkus.arc.ManagedContext;
import javafx.concurrent.Task;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.usecase.StatistiquesDepensesNatureService;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

public class PieDepensesTask extends Task<Map<String, BigDecimal>> {

    private final StatistiquesDepensesNatureService service;
    private final int annee;
    private final Compte compte; // null = tous les comptes
    private final boolean exclureVirements;

    public PieDepensesTask(final StatistiquesDepensesNatureService service, final int annee,
                           final Compte compte, final boolean exclureVirements) {
        this.service = Objects.requireNonNull(service, "service ne doit pas être null");
        this.annee = annee;
        this.compte = compte;
        this.exclureVirements = exclureVirements;
    }

    @Override
    protected Map<String, BigDecimal> call() {
        updateMessage("Calcul des dépenses par nature (" + annee + ")...");
        if (isCancelled()) {
            return Map.of();
        }
        final ManagedContext requestContext = Arc.container() != null
                ? Arc.container().requestContext()
                : null;
        final boolean activated = requestContext != null && !requestContext.isActive();
        if (activated) {
            requestContext.activate();
        }
        try {
            final Map<String, BigDecimal> resultat =
                    service.calculerDepensesAnnuellesParNature(annee, compte, exclureVirements);
            updateMessage("Calcul terminé.");
            return resultat;
        } finally {
            if (activated) {
                requestContext.deactivate();
            } else if (requestContext != null && requestContext.isActive()) {
                // Ne pas fermer un contexte géré par l'appelant
            }
        }
    }
}
