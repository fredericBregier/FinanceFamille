package org.famille.finances.application;

import io.quarkus.logging.Log;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.famille.finances.backend.ExportJsonService;
import org.famille.finances.backend.ImportJsonService;
import org.famille.finances.backend.ServiceSauvegardeH2;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.usecase.GestionCache;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.famille.finances.application.MainApp.JSON_EXTENSION;

/**
 * Contrôleur dédié aux opérations d'import / export (ZIP, SQL, JSON) lancées depuis MainApp.
 */
public class MainAppExchangeController {

    private final ServiceSauvegardeH2 serviceSauvegardeH2;
    private final ConfigurationFinancesService configurationFinancesService;
    private final ExportJsonService exportJsonService;
    private final ImportJsonService importJsonService;
    private final GestionCache gestionCache;
    private final Runnable onDataReloaded;

    public MainAppExchangeController(final ServiceSauvegardeH2 serviceSauvegardeH2,
                                     final ConfigurationFinancesService configurationFinancesService,
                                     final ExportJsonService exportJsonService,
                                     final ImportJsonService importJsonService,
                                     final GestionCache gestionCache,
                                     final Runnable onDataReloaded) {
        this.serviceSauvegardeH2 = serviceSauvegardeH2;
        this.configurationFinancesService = configurationFinancesService;
        this.exportJsonService = exportJsonService;
        this.importJsonService = importJsonService;
        this.gestionCache = gestionCache;
        this.onDataReloaded = onDataReloaded;
    }

    public void ouvrirPopupExportZip(final Button bouton) {
        final Window fenetre = bouton.getScene() != null ? bouton.getScene().getWindow() : null;

        final FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Exporter une sauvegarde ZIP H2");
        fileChooser.setInitialFileName(ServiceSauvegardeH2.SAUVEGARDE_FINANCES_ZIP);
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter(ServiceSauvegardeH2.ARCHIVES_ZIP_ZIP,
                        ServiceSauvegardeH2.EXTENSION_ZIP));

        final Path dossierDefaut = configurationFinancesService.dossierSauvegardes();
        if (dossierDefaut.toFile().isDirectory()) {
            fileChooser.setInitialDirectory(dossierDefaut.toFile());
        }

        final File fichierChoisi = fileChooser.showSaveDialog(fenetre);
        if (fichierChoisi == null) {
            return;
        }

        final Path cheminZip =
                serviceSauvegardeH2.construireCheminZip(fichierChoisi, dossierDefaut);
        bouton.setDisable(true);

        final Task<Path> tache = new Task<>() {
            @Override
            protected Path call() throws Exception {
                return serviceSauvegardeH2.exporterBackupZip(cheminZip);
            }
        };

        tache.setOnSucceeded(_ -> {
            bouton.setDisable(false);
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.INFORMATION, "Sauvegarde ZIP",
                    "Archive créée :\n" + tache.getValue());
        });

        tache.setOnFailed(_ -> {
            bouton.setDisable(false);
            final Throwable ex = tache.getException();
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.ERROR,
                    "Erreur de sauvegarde ZIP",
                    ex != null ? ex.getMessage() : "Erreur lors de la création de l'archive ZIP.");
        });

        Thread.ofVirtual().start(tache);
    }

    public void ouvrirPopupExportSql(final Button bouton) {
        final Window fenetre = bouton.getScene() != null ? bouton.getScene().getWindow() : null;

        final FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Exporter une sauvegarde SQL H2");
        fileChooser.setInitialFileName(ServiceSauvegardeH2.FICHIER_SQL_DEFAUT);
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter(ServiceSauvegardeH2.MESSAGE_FICHIER_SQL,
                        ServiceSauvegardeH2.EXTENSION_SQL));

        final Path dossierDefaut = configurationFinancesService.dossierSauvegardes();
        if (dossierDefaut.toFile().isDirectory()) {
            fileChooser.setInitialDirectory(dossierDefaut.toFile());
        }

        final File fichierChoisi = fileChooser.showSaveDialog(fenetre);
        if (fichierChoisi == null) {
            return;
        }

        final Path cheminFinal =
                serviceSauvegardeH2.construireCheminSql(fichierChoisi, dossierDefaut);
        bouton.setDisable(true);

        final Task<Path> tache = new Task<>() {
            @Override
            protected Path call() throws Exception {
                return serviceSauvegardeH2.exporterScriptSql(cheminFinal);
            }
        };

        tache.setOnSucceeded(_ -> {
            bouton.setDisable(false);
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.INFORMATION, "Sauvegarde SQL",
                    "Export terminé :\n" + tache.getValue());
        });

        tache.setOnFailed(_ -> {
            bouton.setDisable(false);
            final Throwable ex = tache.getException();
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.ERROR, "Erreur de sauvegarde",
                    ex != null ? ex.getMessage() : "Erreur lors de l'export SQL.");
        });

        Thread.ofVirtual().start(tache);
    }

    public void ouvrirPopupImportSql(final Button bouton) {
        final Window fenetre = bouton.getScene() != null ? bouton.getScene().getWindow() : null;

        final FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Importer une sauvegarde SQL H2");
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter(ServiceSauvegardeH2.MESSAGE_FICHIER_SQL,
                        ServiceSauvegardeH2.EXTENSION_SQL));

        final Path dossierDefaut = configurationFinancesService.dossierSauvegardes();
        if (dossierDefaut.toFile().isDirectory()) {
            fileChooser.setInitialDirectory(dossierDefaut.toFile());
        }

        final File fichierChoisi = fileChooser.showOpenDialog(fenetre);
        if (fichierChoisi == null) {
            return;
        }

        final Path cheminSql = fichierChoisi.toPath().toAbsolutePath().normalize();
        bouton.setDisable(true);

        final Task<Void> tache = new Task<>() {
            @Override
            protected Void call() throws Exception {
                serviceSauvegardeH2.importerScriptSql(cheminSql);
                return null;
            }
        };

        tache.setOnSucceeded(_ -> {
            bouton.setDisable(false);
            gestionCache.viderCache();
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.INFORMATION, "Importation SQL",
                    "Script rejoué avec succès :\n" + cheminSql);

        });

        tache.setOnFailed(_ -> {
            bouton.setDisable(false);
            final Throwable ex = tache.getException();
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.ERROR, "Erreur d'importation",
                    ex != null ? ex.getMessage() : "Erreur lors de l'exécution du script SQL.");
        });

        Thread.ofVirtual().start(tache);
    }

    public void ouvrirPopupExportJson(final Stage owner) {
        final FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter le budget en JSON");
        final String stamp = LocalDateTime.now(Clock.systemDefaultZone())
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        chooser.setInitialFileName("budget-quarkus-" + stamp + JSON_EXTENSION);
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Fichiers JSON (*.json)", "*.json"));

        final Path dossierDefaut = configurationFinancesService.dossierSauvegardes();
        if (dossierDefaut != null && dossierDefaut.toFile().isDirectory()) {
            chooser.setInitialDirectory(dossierDefaut.toFile());
        }

        final File choisi = chooser.showSaveDialog(owner);
        if (choisi == null) {
            return;
        }

        final Task<Path> tache = new Task<>() {
            @Override
            protected Path call() throws Exception {
                final Path cible =
                        choisi.toPath().toString().endsWith(JSON_EXTENSION) ? choisi.toPath() :
                                Path.of(choisi.toPath() + JSON_EXTENSION);
                return exportJsonService.exportToFile(cible);
            }
        };
        tache.setOnSucceeded(_ -> {
            final Path out = tache.getValue();
            long taille = 0L;
            try {
                taille = Files.size(out);
            } catch (final IOException _) {
                // Ignore
            }
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.INFORMATION, "Export JSON",
                    "Export terminé :\n" + out + "\nTaille : " + taille + " octets");
        });
        tache.setOnFailed(_ -> MainAppExportSupport.afficherAlert(null, Alert.AlertType.ERROR,
                "Erreur export JSON",
                tache.getException() != null ? tache.getException().getMessage() :
                        "Erreur inconnue."));
        new Thread(tache, "export-json-jfx").start();
    }

    public void ouvrirPopupImportJson(final Stage owner, final Button bouton) {
        final FileChooser chooser = new FileChooser();
        chooser.setTitle("Importer un budget JSON");
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Fichiers JSON (*.json)", "*.json"));

        final Path dossierDefaut = configurationFinancesService.dossierSauvegardes();
        if (dossierDefaut != null && dossierDefaut.toFile().isDirectory()) {
            chooser.setInitialDirectory(dossierDefaut.toFile());
        }

        final File choisi = chooser.showOpenDialog(owner);
        if (choisi == null) {
            return;
        }

        bouton.setDisable(true);

        final Task<ImportOutcome> tache = new Task<>() {
            @Override
            protected ImportOutcome call() throws Exception {
                final Path backupZip = serviceSauvegardeH2.sauvegarderAutoZipAvecRotation();
                final ImportJsonService.ImportReport report =
                        importJsonService.importFromFile(choisi.toPath());
                return new ImportOutcome(backupZip, report);
            }
        };
        tache.setOnSucceeded(_ -> {
            bouton.setDisable(false);
            final ImportOutcome outcome = tache.getValue();
            try {
                gestionCache.viderCache();
                if (onDataReloaded != null) {
                    onDataReloaded.run();
                }
            } catch (final RuntimeException ex) {
                Log.error("Rafraichissement UI apres import JSON en erreur", ex);
            }
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.INFORMATION, "Import JSON",
                    "Sauvegarde auto :\n" + outcome.backupZip() + "\n\nImporté (" +
                            choisi.getName() + ") :\n" + outcome.report().formatResume());
        });
        tache.setOnFailed(_ -> {
            bouton.setDisable(false);
            final Throwable ex = tache.getException();
            MainAppExportSupport.afficherAlert(null, Alert.AlertType.ERROR, "Erreur import JSON",
                    ex != null ? ex.getMessage() : "Erreur inconnue.");
        });
        new Thread(tache, "import-json-jfx").start();
    }

    private record ImportOutcome(Path backupZip, ImportJsonService.ImportReport report) {
    }
}
