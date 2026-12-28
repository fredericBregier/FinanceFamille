package org.famille.finances.application.projection;

import javafx.scene.chart.NumberAxis;
import org.famille.finances.metier.dto.PointProjectionMensuel;

import java.math.BigDecimal;
import java.util.List;

/**
 * Helpers de calcul d'échelle et de graduation pour le graphique de projection.
 */
public final class ProjectionChartHelper {

    public static final double CENT = 100.0;

    private ProjectionChartHelper() {
    }

    public static void ajusterEchelleSolde(final NumberAxis axeSolde,
                                           final List<PointProjectionMensuel> points) {
        if (axeSolde == null || points == null || points.isEmpty()) {
            return;
        }
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (final PointProjectionMensuel point : points) {
            final BigDecimal solde = point.soldeDebutMois();
            if (solde == null) {
                continue;
            }
            final double v = solde.doubleValue();
            if (v < min) {
                min = v;
            }
            if (v > max) {
                max = v;
            }
        }
        if (!Double.isFinite(min) || !Double.isFinite(max)) {
            return;
        }
        if (Double.compare(min, max) == 0) {
            min -= CENT;
            max += CENT;
        }
        final double etendue = max - min;
        final double marge = etendue * 0.08;
        final double borneBasse = min - marge;
        final double borneHaute = max + marge;
        axeSolde.setAutoRanging(false);
        axeSolde.setLowerBound(borneBasse);
        axeSolde.setUpperBound(borneHaute);
        axeSolde.setTickUnit(calculerPasGraduation(borneHaute - borneBasse));
    }

    public static double calculerPasGraduation(final double etendue) {
        if (etendue <= 0) {
            return CENT;
        }
        final double brut = etendue / 8.0;
        final double puissance = Math.pow(10, Math.floor(Math.log10(brut)));
        final double normalise = brut / puissance;
        if (normalise <= 1.0) {
            return puissance;
        }
        if (normalise <= 2.0) {
            return 2.0 * puissance;
        }
        if (normalise <= 5.0) {
            return 5.0 * puissance;
        }
        return 10.0 * puissance;
    }
}
