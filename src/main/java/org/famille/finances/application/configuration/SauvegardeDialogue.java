package org.famille.finances.application.configuration;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class SauvegardeDialogue extends Stage {

    public SauvegardeDialogue(final Window proprietaire, final Runnable onZip,
                              final Runnable onExportSql, final Runnable onImportSql,
                              final Runnable onExportJson, final Runnable onImportJson) {
        initModality(Modality.WINDOW_MODAL);
        if (proprietaire != null) {
            initOwner(proprietaire);
        }
        setTitle("Sauvegarde, restauration et échanges");

        final Label titreBase = new Label("Base de données");
        titreBase.setStyle("-fx-font-weight: bold;");

        final Button btnZip = new Button("Sauvegarder ZIP DB");
        final Button btnExportSql = new Button("Sauvegarder Comptes DB");
        final Button btnImportSql = new Button("Restaurer Comptes DB");

        final Label titreJson = new Label("Échanges JSON");
        titreJson.setStyle("-fx-font-weight: bold;");

        final Button btnExportJson = new Button("Exporter JSON");
        final Button btnImportJson = new Button("Importer JSON");
        final Button btnFermer = new Button("Fermer");

        for (final Button b : new Button[]{btnZip, btnExportSql, btnImportSql, btnExportJson,
                btnImportJson, btnFermer}) {
            b.setMaxWidth(Double.MAX_VALUE);
        }

        btnZip.setOnAction(e -> {
            if (onZip != null) {
                onZip.run();
            }
        });
        btnExportSql.setOnAction(e -> {
            if (onExportSql != null) {
                onExportSql.run();
            }
        });
        btnImportSql.setOnAction(e -> {
            if (onImportSql != null) {
                onImportSql.run();
            }
        });
        btnExportJson.setOnAction(e -> {
            if (onExportJson != null) {
                onExportJson.run();
            }
        });
        btnImportJson.setOnAction(e -> {
            if (onImportJson != null) {
                onImportJson.run();
            }
        });
        btnFermer.setOnAction(e -> close());

        final VBox root =
                new VBox(10, titreBase, btnZip, btnExportSql, btnImportSql, new Separator(),
                        titreJson, btnExportJson, btnImportJson, new Separator(), btnFermer);
        root.setPadding(new Insets(16));
        setScene(new Scene(root, 320, 340));
    }
}
