package org.famille.finances.application;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.stage.Stage;

/**
 * Helpers d'interface partagés pour les actions d'export/import de MainApp.
 */
public final class MainAppExportSupport {

    private MainAppExportSupport() {
    }

    public static Button createMenuButton(final String text) {
        final Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static void afficherAlert(final Stage owner,
                                     final Alert.AlertType type,
                                     final String titre,
                                     final String message) {
        final Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(titre);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
