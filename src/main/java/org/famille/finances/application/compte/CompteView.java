package org.famille.finances.application.compte;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.famille.finances.metier.usecase.CalculDeltaAjustement;
import org.famille.finances.metier.usecase.CalculParMois;
import org.famille.finances.metier.usecase.VirementService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Function;

import static org.famille.finances.application.transverse.OutilsJfx.FX_ALIGNMENT_MONTANT;
import static org.famille.finances.application.transverse.OutilsJfx.FX_FONT_STYLE_TITLE;
import static org.famille.finances.application.transverse.OutilsJfx.PREF_WIDTH;
import static org.famille.finances.application.transverse.OutilsJfx.PREF_WIDTH_COL;
import static org.famille.finances.application.transverse.OutilsJfx.TOP_RIGHT_BOTTOM_LEFT;

@ApplicationScoped
public class CompteView {
    // On transforme la liste Java classique en ObservableList (magie réactive JavaFX)
    private final ObservableList<Compte> comptesObservables = FXCollections.observableArrayList();
    private final ObservableList<Nature> natureObservables = FXCollections.observableArrayList();
    private final TableView<Compte> tableView = new TableView<>();
    private final VBox vbox = new VBox(TOP_RIGHT_BOTTOM_LEFT);
    private final JfxMetierInterface jfxMetierInterface;
    private final CalculParMois calculParMois;
    private final CalculDeltaAjustement calculDeltaAjustement;
    private final VirementService virementService;
    private final ConfigurationFinancesService configurationFinancesService;
    private final IntegerProperty anneeSelectionnee =
            new SimpleIntegerProperty(LocalDate.now(Clock.systemDefaultZone()).getYear());
    private final ObjectProperty<LocalDate> dateReference =
            new SimpleObjectProperty<>(calculerDateReference(anneeSelectionnee.get()));
    private TableColumn<Compte, BigDecimal> colRecettesAnnee;
    private TableColumn<Compte, BigDecimal> colDepensesAnnee;

    public CompteView(final JfxMetierInterface jfxMetierInterface,
                      final CalculParMois calculParMois,
                      final CalculDeltaAjustement calculDeltaAjustement,
                      final VirementService virementService,
                      final ConfigurationFinancesService configurationFinancesService) {
        this.jfxMetierInterface = jfxMetierInterface;
        this.calculParMois = calculParMois;
        this.calculDeltaAjustement = calculDeltaAjustement;
        this.virementService = virementService;
        this.configurationFinancesService = configurationFinancesService;
    }


    // --- Vue 1 : Gestion des Comptes ---
    public VBox afficherComptesView() {
        vbox.setPadding(new Insets(TOP_RIGHT_BOTTOM_LEFT));
        final Label title = new Label("Vue : Comptes & Opérations");
        title.setStyle(FX_FONT_STYLE_TITLE);

        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // --- Définition des Colonnes ---
        final TableColumn<Compte, String> colLabel = new TableColumn<>("Libellé");
        colLabel.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().nom()));
        colLabel.setPrefWidth(PREF_WIDTH);

        final TableColumn<Compte, BigDecimal> colAmountInitial = createColAmountInitial();

        final TableColumn<Compte, BigDecimal> colAmount = createColAmount();
        final TableColumn<Compte, BigDecimal> colDelta = createColDelta();

        final TableColumn<Compte, String> colType = new TableColumn<>("Type de Compte");
        colType.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(data.getValue().type().name()));
        colType.setPrefWidth(PREF_WIDTH_COL);

        final int anneeEnCours = LocalDate.now(Clock.systemDefaultZone()).getYear();
        final int anneesFutures = Math.max(0, configurationFinancesService.getAnneesFutures());
        anneeSelectionnee.set(anneeEnCours);
        dateReference.set(calculerDateReference(anneeEnCours));
        colRecettesAnnee = createColRecettesAnnee();
        colDepensesAnnee = createColDepensesAnnee();

        final ComboBox<Integer> anneeComboBox = new ComboBox<>();
        for (int a = anneeEnCours - 10; a <= anneeEnCours + anneesFutures; a++) {
            anneeComboBox.getItems().add(a);
        }
        anneeComboBox.setValue(anneeSelectionnee.get());
        anneeComboBox.valueProperty().addListener((_, _, nouvelleAnnee) -> {
            if (nouvelleAnnee != null && nouvelleAnnee != anneeSelectionnee.get()) {
                anneeSelectionnee.set(nouvelleAnnee);
                dateReference.set(calculerDateReference(nouvelleAnnee));
                mettreAJourTitresColonnesAnnee();
                refresh();
            }
        });

        final HBox header = new HBox(12, title, new Label("Année :"), anneeComboBox);
        header.setAlignment(Pos.CENTER_LEFT);

        prepareTableView();
        // Ajout des colonnes au tableau
        tableView.getColumns().add(colLabel);
        tableView.getColumns().add(colAmountInitial);
        tableView.getColumns().add(colAmount);
        tableView.getColumns().add(colRecettesAnnee);
        tableView.getColumns().add(colDepensesAnnee);
        tableView.getColumns().add(colDelta);
        tableView.getColumns().add(colType);

        // --- Chargement des données ---
        recupererLesComptes();
        recupererLesNatures();

        // On injecte les données dans le tableau
        tableView.setItems(comptesObservables);

        // Pour que le tableau prenne bien toute la place disponible
        VBox.setVgrow(tableView, Priority.ALWAYS);

        vbox.getChildren().addAll(header, tableView);
        return vbox;
    }

    private TableColumn<Compte, BigDecimal> createColAmountInitial() {
        final TableColumn<Compte, BigDecimal> colAmount = new TableColumn<>("Solde Initial (€)");
        colAmount.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(data.getValue().balanceInitial()));
        colAmount.setPrefWidth(PREF_WIDTH_COL);
        colAmount.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                } else {
                    setText(OutilsJfx.decimalFormat().format(montant));
                    setStyle(FX_ALIGNMENT_MONTANT);
                }
            }
        });
        return colAmount;
    }

    private TableColumn<Compte, BigDecimal> createColAmount() {
        return createColonneMontantDynamique("Solde (€)", (compte, ref) -> {
            try {
                // dernierPerequation() s'arrête à la fin du mois précédent la date passée :
                // on passe le 1er du mois suivant pour inclure le mois courant / décembre.
                final LocalDate dateLimite = ref.withDayOfMonth(1).plusMonths(1);
                return calculParMois.dernierPerequation(dateLimite, compte.id()).montantReel();
            } catch (final RuntimeException ex) {
                Log.warnf(ex, "Impossible de calculer le solde pour le compte %d", compte.id());
                return BigDecimal.ZERO;
            }
        });
    }

    private TableColumn<Compte, BigDecimal> createColDelta() {
        return createColonneMontantDynamique("Delta (€)",
                (compte, ref) -> calculDeltaAjustement.calculerResumeAnnuelCompte(compte.id(), ref)
                        .delta());
    }

    private static LocalDate calculerDateReference(final int annee) {
        final LocalDate aujourdHui = LocalDate.now(Clock.systemDefaultZone());
        if (annee == aujourdHui.getYear()) {
            return aujourdHui;
        }
        return LocalDate.of(annee, 12, 31);
    }

    private void mettreAJourTitresColonnesAnnee() {
        final int annee = anneeSelectionnee.get();
        if (colRecettesAnnee != null) {
            colRecettesAnnee.setText("Recettes " + annee + " (€)");
        }
        if (colDepensesAnnee != null) {
            colDepensesAnnee.setText("Dépenses " + annee + " (€)");
        }
    }

    private TableColumn<Compte, BigDecimal> createColRecettesAnnee() {
        return createColonneMontantDynamique("Recettes " + anneeSelectionnee.get() + " (€)",
                (compte, ref) -> calculDeltaAjustement.calculerResumeAnnuelCompte(compte.id(), ref)
                        .recettes());
    }

    private TableColumn<Compte, BigDecimal> createColDepensesAnnee() {
        return createColonneMontantDynamique("Dépenses " + anneeSelectionnee.get() + " (€)",
                (compte, ref) -> calculDeltaAjustement.calculerResumeAnnuelCompte(compte.id(), ref)
                        .depenses());
    }

    @FunctionalInterface
    private interface ExtracteurMontantDate {
        BigDecimal extraire(Compte compte, LocalDate dateRef);
    }

    private TableColumn<Compte, BigDecimal> createColonneMontantDynamique(final String titre,
                                                                          final ExtracteurMontantDate extracteur) {
        final TableColumn<Compte, BigDecimal> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(data -> {
            final Compte compte = data.getValue();
            return Bindings.createObjectBinding(
                    () -> compte == null ? null : extracteur.extraire(compte, dateReference.get()),
                    dateReference);
        });
        colonne.setPrefWidth(PREF_WIDTH_COL);
        colonne.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(OutilsJfx.decimalFormat().format(montant));
                    setStyle(FX_ALIGNMENT_MONTANT);
                }
            }
        });
        return colonne;
    }

    private void prepareTableView() {
        tableView.setRowFactory(_ -> {
            final TableRow<Compte> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    final Compte selection = row.getItem();

                    afficherDetail(selection);
                }
            });
            final ContextMenu contextMenu = new ContextMenu();

            final MenuItem deleteItem = new MenuItem("Supprimer le compte");
            deleteItem.setOnAction(_ -> {
                if (!row.isEmpty()) {
                    handleDeleteAccount(row.getItem());
                }
            });
            contextMenu.getItems().add(deleteItem);

            final MenuItem detailItem = new MenuItem("Afficher le détail par mois");
            detailItem.setOnAction(_ -> {
                if (!row.isEmpty()) {
                    afficherDetail(row.getItem());
                }
            });
            contextMenu.getItems().add(detailItem);

            row.contextMenuProperty()
                    .bind(Bindings.when(row.emptyProperty()).then((ContextMenu) null)
                            .otherwise(contextMenu));
            return row;
        });
        // 2. Touche Supprimer (DELETE / BACK_SPACE) au clavier
        tableView.setOnKeyPressed(event -> {
            final Compte selectedAccount = tableView.getSelectionModel().getSelectedItem();
            if (selectedAccount != null &&
                    (event.getCode() == KeyCode.DELETE || event.getCode() == KeyCode.BACK_SPACE)) {
                handleDeleteAccount(selectedAccount);
            } else if (event.getCode() == KeyCode.ESCAPE) {
                tableView.getSelectionModel().clearSelection();
            } else if (selectedAccount != null && event.getCode() == KeyCode.ENTER &&
                    !event.isAltDown() && !event.isControlDown() && !event.isShiftDown()) {
                afficherDetail(selectedAccount);
            }
            event.consume();
        });
    }

    private void recupererLesComptes() {
        // On appelle notre fonction de base de données
        comptesObservables.setAll(jfxMetierInterface.listerComptes());
    }

    private void recupererLesNatures() {
        // On appelle notre fonction de base de données
        natureObservables.setAll(jfxMetierInterface.listerNatures());
    }

    private TableColumn<Compte, BigDecimal> createColonneMontant(final String titre,
                                                                 final Function<Compte,
                                                                         BigDecimal> extracteur) {
        final TableColumn<Compte, BigDecimal> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(extracteur.apply(data.getValue())));
        colonne.setPrefWidth(PREF_WIDTH_COL);
        colonne.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(OutilsJfx.decimalFormat().format(montant));
                    setStyle(FX_ALIGNMENT_MONTANT);
                }
            }
        });
        return colonne;
    }

    private void afficherDetail(final Compte selection) {
        // On récupère l'ID caché et on ouvre la nouvelle vue
        final long idMasque = selection.id();
        new DetailCompteStage(idMasque, comptesObservables, natureObservables, jfxMetierInterface,
                calculParMois, calculDeltaAjustement, virementService).showAndWait();
        refresh();
    }

    private void handleDeleteAccount(final Compte accountToDelete) {
        final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        // Récupération dynamique de la fenêtre parente (Stage) depuis la vue actuelle (cette VBox)
        if (vbox.getScene() != null && vbox.getScene().getWindow() != null) {
            alert.initOwner(vbox.getScene().getWindow());
        }
        alert.setTitle("Suppression d'un compte");
        alert.setHeaderText("Confirmer la suppression du compte « " + accountToDelete.nom() + " »");
        alert.setContentText(
                "Attention : cette action supprimera également toutes les opérations et " +
                        "péréquations ou intérêts liés à ce compte de manière définitive.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // 1. Suppression en base de données (le service gère la cascade des opérations)
                jfxMetierInterface.supprimerCompteEtDependances(accountToDelete);

                // 2. Retrait direct de la liste observable pour rafraîchir l'affichage
                // instantanément
                comptesObservables.remove(accountToDelete);
            }
        });
    }

    public void refresh() {
        recupererLesComptes();
        recupererLesNatures();
        tableView.refresh();
    }

    // --- Exemple de Fenêtre Modale (Pop-up pour creer un compte) ---
    public void gererAjoutCompte(final Stage ownerStage) {
        final Compte select = tableView.getSelectionModel().getSelectedItem();
        final CompteDialog dialog = new CompteDialog(ownerStage, select);

        // Affiche la modale et attend que l'utilisateur valide ou annule
        final Optional<Compte> result = dialog.showAndWait();
        if (result.isPresent()) {
            // 1. Ici, cas d'usage / repository pour sauvegarder en base
            final Compte compte = jfxMetierInterface.mettreAJourCompte(select, result.get(),
                    dialog.getDatePlusAncienneModifTaux());

            // 2. Met à jour ObservableList pour que le TableView s'actualise tout seul
            if (select == null) {
                comptesObservables.add(compte);
            } else {
                final int index = comptesObservables.indexOf(select);
                if (index >= 0) {
                    comptesObservables.set(index, compte);
                }
            }
        }
    }

}
