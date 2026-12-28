package org.famille.finances.application.projection;

import javafx.scene.chart.PieChart;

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

}
