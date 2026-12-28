package org.famille.finances.application.projection;

import javafx.scene.chart.PieChart;
import javafx.scene.control.Tooltip;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Helpers de construction et d'infobulles pour le PieChart de répartition des dépenses.
 */
public final class RepartitionChartHelper {

    private RepartitionChartHelper() {
    }

    public static PieChart creerPieChart() {
        final PieChart chart = new PieChart();
        chart.setAnimated(false);
        chart.setLabelsVisible(true);
        chart.setLegendVisible(true);
        return chart;
    }

    public static void installerInfobulles(final List<PieChart.Data> slices,
                                           final BigDecimal total) {
        if (slices == null || slices.isEmpty() || total == null
                || total.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        for (final PieChart.Data data : slices) {
            if (data.getNode() == null) {
                continue;
            }
            final BigDecimal valeur = BigDecimal.valueOf(data.getPieValue());
            final BigDecimal pct = valeur.multiply(BigDecimal.valueOf(100))
                    .divide(total, 1, RoundingMode.HALF_UP);
            final Tooltip tip = new Tooltip(
                    data.getName() + " : " + GestionEuros.formaterEuros(valeur)
                            + " (" + pct.toPlainString() + " %)");
            Tooltip.install(data.getNode(), tip);
        }
    }
}
