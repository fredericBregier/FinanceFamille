package org.famille.finances.application.operation;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.dto.VirementAffichage;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.famille.finances.application.transverse.OutilsJfx.GRID_GAP;
import static org.famille.finances.application.transverse.OutilsJfx.ID_EMPTY;
import static org.famille.finances.application.transverse.OutilsJfx.TOP_RIGHT_BOTTOM_LEFT;
import static org.famille.finances.configuration.ConfigurationFinancesService.ID_VIREMENT_OPERATION;

public class VirementDialog extends Dialog<VirementAffichage> {

    private final TextField labelField = new TextField();
    private final TextField montantField = new TextField();
    private final ComboBox<Compte> accountComboBox = new ComboBox<>();
    private final ComboBox<TypeFrequence> frequenceComboBox = new ComboBox<>();
    private final Spinner<Integer> frequenceCountSpinner = new Spinner<>(1, 120, 1);
    private final ComboBox<Compte> compteCibleComboBox = new ComboBox<>();
    private final ComboBox<Nature> natureComboBox = new ComboBox<>();
    private final DatePicker datePicker =
            OutilsJfx.creerDatePicker(LocalDate.now(Clock.systemDefaultZone()));
    private final DatePicker datePickerFin =
            OutilsJfx.creerDatePicker(LocalDate.now(Clock.systemDefaultZone()));
    private final Long existingOperationId; // null si création, id si édition
    private final UUID existingUUID;

    public VirementDialog(final Stage ownerStage, final List<Compte> comptes,
                          final List<Nature> natures, final long compteId,
                          final VirementAffichage operationToEdit, final boolean duplication,
                          final LocalDate jourActuel) {
        this.existingOperationId =
                operationToEdit != null ? operationToEdit.operationAffichage().id() : null;
        existingUUID =
                operationToEdit != null ? operationToEdit.operationAffichage().virement() : null;
        final long cibleId = operationToEdit != null ? operationToEdit.idCompteCible() : compteId;

        if (ownerStage != null) {
            initOwner(ownerStage);
            initModality(Modality.APPLICATION_MODAL);
        }

        if (duplication) {
            setTitle("Création d'un duplicat d'un virement");
        } else {
            setTitle(operationToEdit == null ? "Nouveau viremnt" : "Modifier le virement");
        }
        setHeaderText("Saisissez les détails du Virement.");

        final ButtonType saveButtonType =
                new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        final GridPane grid = new GridPane(GRID_GAP, GRID_GAP);
        grid.setPadding(new Insets(TOP_RIGHT_BOTTOM_LEFT));

        frequenceComboBox.getItems().addAll(TypeFrequence.values());
        frequenceCountSpinner.setEditable(true);

        compteCibleComboBox.getItems().addAll(comptes);
        // Définition de la conversion pour l'affichage
        compteCibleComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(final Compte compte) {
                // Ce qui s'affiche dans la liste et le champ sélectionné
                return compte == null ? "" : compte.nom();
            }

            @Override
            public Compte fromString(final String string) {
                // Non utilisé pour un ComboBox standard non éditable,
                // mais obligatoire d'implémenter la méthode.
                return null;
            }
        });

        montantField.setPromptText("Ex : 45.00");

        accountComboBox.getItems().addAll(comptes);
        accountComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(final Compte compte) {
                // Ce qui s'affiche dans la liste et le champ sélectionné
                return compte == null ? "" : compte.nom();
            }

            @Override
            public Compte fromString(final String string) {
                // Non utilisé pour un ComboBox standard non éditable,
                // mais obligatoire d'implémenter la méthode.
                return null;
            }
        });

        if (natures != null && !natures.isEmpty()) {
            natureComboBox.getItems().addAll(natures);
        }
        natureComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(final Nature nature) {
                return nature == null ? "" : nature.libelle();
            }

            @Override
            public Nature fromString(final String string) {
                return null;
            }
        });

        // Pré-remplissage si mode édition
        if (operationToEdit != null) {
            datePicker.setValue(operationToEdit.operationAffichage().debut());
            datePickerFin.setValue(operationToEdit.operationAffichage().fin());
            labelField.setText(operationToEdit.operationAffichage().label());
            montantField.setText(String.valueOf(operationToEdit.operationAffichage().montant()));
            frequenceComboBox.setValue(operationToEdit.operationAffichage().typeFrequence());
            frequenceCountSpinner.getValueFactory()
                    .setValue(Math.max(1, operationToEdit.operationAffichage().frequence()));
            accountComboBox.setValue(comptes.stream()
                    .filter(a -> a.id() == operationToEdit.operationAffichage().idCompte())
                    .findFirst().orElse(comptes.getFirst()));
            compteCibleComboBox.setValue(comptes.stream().filter(a -> a.id() == cibleId).findFirst()
                    .orElse(comptes.getFirst()));
            final long natureId = operationToEdit.operationAffichage().idNature();
            natureComboBox.setValue(
                    natureComboBox.getItems().stream().filter(n -> n.id() == natureId).findFirst()
                            .orElseGet(() -> natureComboBox.getItems().stream()
                                    .filter(n -> n.id() == ID_VIREMENT_OPERATION).findFirst()
                                    .orElse(natureComboBox.getItems().isEmpty() ? null :
                                            natureComboBox.getItems().getFirst())));
        } else {
            datePicker.setValue(jourActuel);
            datePickerFin.setValue(null);
            frequenceComboBox.getSelectionModel().select(TypeFrequence.UNIQUE);
            accountComboBox.setValue(comptes.stream().filter(a -> a.id() == cibleId).findFirst()
                    .orElse(comptes.getFirst()));
            compteCibleComboBox.setValue(comptes.getFirst());
            natureComboBox.setValue(
                    natureComboBox.getItems().stream().filter(n -> n.id() == ID_VIREMENT_OPERATION)
                            .findFirst().orElse(natureComboBox.getItems().isEmpty() ? null :
                                    natureComboBox.getItems().getFirst()));
        }

        grid.add(new Label("Compte Source :"), 0, 0);
        grid.add(accountComboBox, 1, 0);
        grid.add(new Label("Date Début :"), 0, 1);
        grid.add(datePicker, 1, 1);
        grid.add(new Label("Date Fin :"), 2, 1);
        grid.add(datePickerFin, 3, 1);
        grid.add(new Label("Libellé :"), 0, 2);
        grid.add(labelField, 1, 2);
        grid.add(new Label("Montant (€) :"), 0, 3);
        grid.add(montantField, 1, 3);
        grid.add(new Label("Compte Cible :"), 0, 4);
        grid.add(compteCibleComboBox, 1, 4);
        grid.add(new Label("Nature :"), 2, 4);
        grid.add(natureComboBox, 3, 4);
        grid.add(new Label("Fréquence :"), 0, 5);
        grid.add(frequenceComboBox, 1, 5);
        grid.add(new Label("Répétitions :"), 2, 5);
        grid.add(frequenceCountSpinner, 3, 5);

        getDialogPane().setContent(grid);

        // Validation dynamique : désactive le bouton si le montant ou le libellé est vide
        creerButtonOk(saveButtonType);

        gererLesInteractions(duplication, saveButtonType);
    }

    private void creerButtonOk(final ButtonType saveButtonType) {
        final Node saveButton = getDialogPane().lookupButton(saveButtonType);
        final BooleanBinding formInvalid = Bindings.createBooleanBinding(() -> {
                    final String libelle = labelField.getText();
                    if (libelle == null || libelle.trim().isEmpty()) {
                        return true;
                    }
                    final String montantTxt = montantField.getText();
                    if (montantTxt == null || montantTxt.trim().isEmpty()) {
                        return true;
                    }
                    try {
                        final BigDecimal montant =
                                GestionEuros.depuisDoubleString(montantTxt.trim());
                        if (montant.compareTo(BigDecimal.ZERO) <= 0) {
                            return true;
                        }
                    } catch (NumberFormatException _) {
                        return true;
                    }
                    return accountComboBox.getValue() == null || compteCibleComboBox.getValue() == null ||
                            datePicker.getValue() == null;
                }, labelField.textProperty(), montantField.textProperty(),
                accountComboBox.valueProperty(),
                compteCibleComboBox.valueProperty(), datePicker.valueProperty());
        saveButton.disableProperty().bind(formInvalid);
    }

    private void gererLesInteractions(final boolean duplication, final ButtonType saveButtonType) {
        setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    final long accountId = accountComboBox.getValue().id();
                    final String label = labelField.getText().trim();
                    final BigDecimal montant =
                            GestionEuros.depuisDoubleString(montantField.getText());
                    final TypeFrequence freq = frequenceComboBox.getValue();
                    final Compte cible = compteCibleComboBox.getValue();
                    final LocalDate date = datePicker.getValue();
                    final LocalDate dateFin = datePickerFin.getValue();
                    validerEditeurSpinner(frequenceCountSpinner);
                    final int freqCount =
                            frequenceCountSpinner.getValue(); // Paramètre riche additionnel

                    if (cible.id() == accountId) {
                        OutilsJfx.showAlert("Erreur de saisie",
                                "Les comptes doivent être différents.");
                        return null;
                    }

                    // Si édition, on garde l'ID existant, sinon ID_EMPTY
                    final long idOp =
                            existingOperationId != null && !duplication ? existingOperationId :
                                    ID_EMPTY;
                    final UUID virement =
                            existingOperationId != null && !duplication ? existingUUID :
                                    UUID.randomUUID();

                    final Nature natureChoisie = natureComboBox.getValue();
                    final long idNature = (natureChoisie != null && natureChoisie.id() > 0L) ?
                            natureChoisie.id() : ID_VIREMENT_OPERATION;

                    return new VirementAffichage(
                            new OperationAffichage(idOp, accountId, idNature, label, montant,
                                    TypeTransaction.DEPENSE, freq, date, freqCount, date, dateFin,
                                    virement), cible.id());
                } catch (NumberFormatException _) {
                    OutilsJfx.showAlert("Erreur de saisie",
                            "Le montant du Virement doit être un nombre valide.");
                    return null;
                }
            }
            return null;
        });
    }

    private static void validerEditeurSpinner(final Spinner<Integer> spinner) {
        if (!spinner.isEditable()) {
            return;
        }
        final String text = spinner.getEditor().getText();
        final SpinnerValueFactory<Integer> factory = spinner.getValueFactory();
        if (factory == null) {
            return;
        }
        final StringConverter<Integer> converter = factory.getConverter();
        if (converter == null) {
            return;
        }
        try {
            final Integer value = converter.fromString(text);
            if (value != null) {
                factory.setValue(value);
            }
        } catch (NumberFormatException _) {
            spinner.getEditor().setText(converter.toString(factory.getValue()));
        }
    }
}
