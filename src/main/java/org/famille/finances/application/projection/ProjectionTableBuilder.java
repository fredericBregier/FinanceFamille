package org.famille.finances.application.projection;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.famille.finances.metier.dto.LigneProjectionMensuelle;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Construction des colonnes et cellules de la TableView de projection.
 */
public final class ProjectionTableBuilder {

    private static final DateTimeFormatter FORMAT_MOIS =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

    private ProjectionTableBuilder() {
    }

    public static void reconstruireColonnes(final TableView<LigneProjectionMensuelle> tableView,
                                            final List<CompteColonne> comptesSelectionnes,
                                            final boolean modeAnnuel) {
        tableView.getColumns().clear();

        final TableColumn<LigneProjectionMensuelle, String> colPeriode =
                new TableColumn<>(modeAnnuel ? "Année" : "Mois");
        colPeriode.setCellValueFactory(cell -> {
            final YearMonth ym = cell.getValue().mois();
            final String texte = modeAnnuel
                    ? String.valueOf(ym.getYear())
                    : ym.format(FORMAT_MOIS);
            return new ReadOnlyStringWrapper(texte);
        });
        colPeriode.setPrefWidth(100);
        tableView.getColumns().add(colPeriode);

        for (final CompteColonne compte : comptesSelectionnes) {
            final TableColumn<LigneProjectionMensuelle, BigDecimal> col =
                    new TableColumn<>(compte.nom());
            col.setCellValueFactory(cell ->
                    new ReadOnlyObjectWrapper<>(cell.getValue().soldePourCompte(compte.id())));
            col.setCellFactory(tv -> creerCelluleMontant(compte.id(), false));
            col.setPrefWidth(120);
            tableView.getColumns().add(col);
        }

        final TableColumn<LigneProjectionMensuelle, BigDecimal> colGlobal =
                new TableColumn<>("Total");
        colGlobal.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().soldeGlobal()));
        colGlobal.setCellFactory(tv -> creerCelluleMontant(null, true));
        colGlobal.setPrefWidth(130);
        tableView.getColumns().add(colGlobal);
    }

    public static TableCell<LigneProjectionMensuelle, BigDecimal> creerCelluleMontant(
            final Long compteId,
            final boolean isGlobal) {
        return new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(GestionEuros.formaterEuros(montant));
                final LigneProjectionMensuelle ligne = getTableRow() != null
                        ? getTableRow().getItem() : null;
                boolean alerte = montant.compareTo(BigDecimal.ZERO) < 0;
                if (ligne != null) {
                    alerte = alerte || (isGlobal
                            ? ligne.globalPassageNegatif()
                            : (compteId != null && ligne.comptesPassageNegatif().contains(compteId)));
                }
                setStyle(alerte
                        ? "-fx-text-fill: #c62828; -fx-font-weight: bold; -fx-alignment: CENTER-RIGHT;"
                        : "-fx-alignment: CENTER-RIGHT;");
            }
        };
    }
}
