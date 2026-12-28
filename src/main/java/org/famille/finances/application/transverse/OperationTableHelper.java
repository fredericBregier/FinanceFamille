package org.famille.finances.application.transverse;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Formatage partagé des colonnes Date et Montant pour les vues de détail d'opérations.
 */
public final class OperationTableHelper {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private OperationTableHelper() {
    }

    public static void formatterColonneDate(
            final TableColumn<OperationAffichage, LocalDate> colonne) {
        colonne.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(final LocalDate date, final boolean empty) {
                super.updateItem(date, empty);
                if (empty || date == null) {
                    setText(null);
                } else {
                    setText(date.format(FORMAT_DATE));
                }
            }
        });
    }

    public static void formatterColonneMontant(
            final TableColumn<OperationAffichage, BigDecimal> colonne) {
        colonne.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                final OperationAffichage row = getTableRow() != null
                        ? getTableRow().getItem() : null;
                setText(GestionEuros.formaterEuros(montant));
                if (row == null) {
                    setStyle("");
                    return;
                }
                if (row.typeTransaction() == TypeTransaction.PEREQUATION) {
                    setStyle(OutilsJfx.FX_STYLE_PEREQUATION);
                } else if (row.typeTransaction() == TypeTransaction.DEPENSE) {
                    setStyle(row.virement() != null ? OutilsJfx.FX_STYLE_DEPENSE_VIREMENT :
                            OutilsJfx.FX_STYLE_DEPENSE);
                } else if (row.typeTransaction() == TypeTransaction.INTERET) {
                    setStyle(OutilsJfx.FX_STYLE_INTERET);
                } else {
                    setStyle(row.virement() != null ? OutilsJfx.FX_STYLE_RECETTE_VIREMENT :
                            OutilsJfx.FX_STYLE_DEFAULT_RECETTE);
                }
            }
        });
    }
}
