package org.famille.finances.application.configuration;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.backend.ExportJsonService;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;

public final class JsonSyncSection extends VBox {

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final ExportJsonService exportJsonService;
    private final Consumer<Path> onImportJsonFile;
    private final Label statusLabel = new Label("Prêt.");

    public JsonSyncSection(final ExportJsonService exportJsonService,
                           final Consumer<Path> onImportJsonFile) {
        super(8);
        this.exportJsonService = Objects.requireNonNull(exportJsonService, "exportJsonService");
        this.onImportJsonFile = Objects.requireNonNull(onImportJsonFile, "onImportJsonFile");

        setPadding(new Insets(OutilsJfx.TOP_RIGHT_BOTTOM_LEFT));

        final Label titre = new Label("Synchronisation JSON (JavaFX / H2)");
        titre.setStyle("-fx-font-weight: bold;");

        final Button btnExporter = new Button("Exporter JSON");
        btnExporter.setOnAction(e -> exporterJson());

        final Button btnImporter = new Button("Importer JSON");
        btnImporter.setOnAction(e -> importerJson());

        final HBox boutons = new HBox(10, btnExporter, btnImporter);
        getChildren().addAll(titre, boutons, statusLabel);
    }

    private void exporterJson() {
        final FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter le budget en JSON");
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Fichiers JSON (*.json)", "*.json"));
        chooser.setInitialFileName(
                "budget-export-" + LocalDateTime.now(Clock.systemDefaultZone()).format(TS_FORMAT) +
                        ".json");

        final Window owner = getScene() != null ? getScene().getWindow() : null;
        final File target = chooser.showSaveDialog(owner);
        if (target == null) {
            return;
        }

        try {
            final Path path = target.toPath();
            final String json = exportJsonService.exportToJson();
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.writeString(path, json, StandardCharsets.UTF_8);
            statusLabel.setText("Exporté : " + path.getFileName());
        } catch (final IOException | RuntimeException ex) {
            statusLabel.setText("Erreur export : " + ex.getMessage());
            afficherErreur("Export JSON impossible", ex.getMessage());
        }
    }

    private void importerJson() {
        final FileChooser chooser = new FileChooser();
        chooser.setTitle("Importer un budget JSON");
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Fichiers JSON (*.json)", "*.json"));

        final Window owner = getScene() != null ? getScene().getWindow() : null;
        final File source = chooser.showOpenDialog(owner);
        if (source == null) {
            return;
        }

        try {
            onImportJsonFile.accept(source.toPath());
            statusLabel.setText("Importé : " + source.getName() + " (base rechargée)");
        } catch (final RuntimeException ex) {
            statusLabel.setText("Erreur import : " + ex.getMessage());
            afficherErreur("Import JSON impossible", ex.getMessage());
        }
    }

    private void afficherErreur(final String titre, final String message) {
        final Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titre);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}