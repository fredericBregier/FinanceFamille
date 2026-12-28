package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class GestionCache {
    private final CalculDeltaAjustement calculDeltaAjustement;
    private final StatistiquesDepensesNatureService statistiquesDepensesNatureService;

    public GestionCache(final CalculDeltaAjustement calculDeltaAjustement,
                        final StatistiquesDepensesNatureService statistiquesDepensesNatureService) {
        this.calculDeltaAjustement = calculDeltaAjustement;
        this.statistiquesDepensesNatureService = statistiquesDepensesNatureService;
    }

    public void viderCache() {
        calculDeltaAjustement.viderCache();
        statistiquesDepensesNatureService.viderCache();
    }
}
