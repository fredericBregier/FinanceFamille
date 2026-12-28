package org.famille.finances.application.projection;

import javafx.scene.control.TableCell;
import org.famille.finances.metier.dto.LigneProjectionMensuelle;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;

/**
 * Construction des cellules de la TableView de projection.
 */
public final class ProjectionTableBuilder {

    private ProjectionTableBuilder() {
    }

    public static TableCell<LigneProjectionMensuelle, BigDecimal> creerCelluleMontant(
            final Long compteId, final boolean isGlobal) {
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
                final LigneProjectionMensuelle ligne =
                        getTableRow() != null ? getTableRow().getItem() : null;
                boolean alerte = montant.compareTo(BigDecimal.ZERO) < 0;
                if (ligne != null) {
                    alerte = alerte || (isGlobal ? ligne.globalPassageNegatif() :
                            (compteId != null && ligne.comptesPassageNegatif().contains(compteId)));
                }
                setStyle(alerte ? "-fx-text-fill: #c62828; -fx-font-weight: bold; -fx-alignment: " +
                        "CENTER-RIGHT;" : "-fx-alignment: CENTER-RIGHT;");
            }
        };
    }
}
