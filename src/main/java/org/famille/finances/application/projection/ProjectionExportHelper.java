package org.famille.finances.application.projection;

import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.famille.finances.application.transverse.OutilsJfx;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Utilitaire d'export PNG pour les vues de projection.
 */
public final class ProjectionExportHelper {

    private ProjectionExportHelper() {
    }

    public static void exporterGraphiquePng(final Node cible, final Window ownerWindow,
                                            final String prefixeFichier) {
        if (cible == null) {
            return;
        }
        final FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter la projection en PNG");
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Image PNG (*.png)", "*.png"));
        final File dossierInitial = dossierExportParDefaut();
        if (dossierInitial != null) {
            chooser.setInitialDirectory(dossierInitial);
        }
        final String horodatage = LocalDateTime.now(Clock.systemDefaultZone())
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setInitialFileName(prefixeFichier + "_" + horodatage + ".png");

        final File fichier = chooser.showSaveDialog(ownerWindow);
        if (fichier == null) {
            return;
        }
        final File cibleFichier = fichier.getName().toLowerCase().endsWith(".png") ? fichier :
                new File(fichier.getParentFile(), fichier.getName() + ".png");

        try {
            final WritableImage snapshot = cible.snapshot(new SnapshotParameters(), null);
            final BufferedImage image = convertirEnBufferedImage(snapshot);
            ImageIO.write(image, "png", cibleFichier);
        } catch (final IOException ex) {
            OutilsJfx.showAlert("Export PNG", "Impossible d'exporter l'image : " + ex.getMessage());
        }
    }

    private static File dossierExportParDefaut() {
        final String home = System.getProperty("user.home");
        if (home != null && !home.isBlank()) {
            final File dossierHome = new File(home);
            if (dossierHome.isDirectory()) {
                final List<String> candidats = List.of("Downloads", "Téléchargements");
                for (final String nom : candidats) {
                    final File dir = new File(dossierHome, nom);
                    if (dir.isDirectory() && dir.canWrite()) {
                        return dir;
                    }
                }
                return dossierHome;
            }
        }
        return null;
    }

    private static BufferedImage convertirEnBufferedImage(final WritableImage fxImage) {
        final int width = (int) Math.max(1, fxImage.getWidth());
        final int height = (int) Math.max(1, fxImage.getHeight());
        final BufferedImage buffered =
                new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final var reader = fxImage.getPixelReader();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        return buffered;
    }
}
