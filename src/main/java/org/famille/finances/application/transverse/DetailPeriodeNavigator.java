package org.famille.finances.application.transverse;

import java.time.Clock;
import java.time.YearMonth;

/**
 * Utilitaire de navigation mensuelle/annuelle pour les écrans de détail.
 */
public final class DetailPeriodeNavigator {

    private DetailPeriodeNavigator() {
    }

    public static YearMonth moisPrecedent(final YearMonth anneeMois) {
        return anneeMois != null ? anneeMois.minusMonths(1) :
                YearMonth.now(Clock.systemDefaultZone()).minusMonths(1);
    }

    public static YearMonth moisSuivant(final YearMonth anneeMois) {
        return anneeMois != null ? anneeMois.plusMonths(1) :
                YearMonth.now(Clock.systemDefaultZone()).plusMonths(1);
    }
}
