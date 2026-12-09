package org.famille.finances.application.nature;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.famille.finances.application.OutilsJfx;
import org.famille.finances.application.operation.OperationDialog;
import org.famille.finances.application.perequation.PerequationDialog;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.famille.finances.metier.usecase.CalculDeltaAjustement;
import org.famille.finances.metier.usecase.CalculParMois;
import org.famille.finances.metier.usecase.VirementService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.famille.finances.application.OutilsJfx.FX_FONT_MOIS;
import static org.famille.finances.application.OutilsJfx.FX_STYLE_DEFAULT_RECETTE;
import static org.famille.finances.application.OutilsJfx.FX_STYLE_DEPENSE;
import static org.famille.finances.application.OutilsJfx.FX_STYLE_INTERET;
import static org.famille.finances.application.OutilsJfx.FX_STYLE_PEREQUATION;
import static org.famille.finances.application.OutilsJfx.ID_EMPTY;
import static org.famille.finances.application.OutilsJfx.PREF_WIDTH;
import static org.famille.finances.application.OutilsJfx.PREF_WIDTH_COL;
import static org.famille.finances.application.OutilsJfx.SPACING;
import static org.famille.finances.application.OutilsJfx.TOP_RIGHT_BOTTOM_LEFT;
import static org.famille.finances.application.OutilsJfx.WINDOWS_HEIGHT;
import static org.famille.finances.application.OutilsJfx.WINDOWS_WIDTH;

public class DetailNatureStage extends Stage {
    private final List<Compte> comptes;
    private final List<Nature> natures;
    private final ObservableList<OperationAffichage> operationsList =
            FXCollections.observableArrayList();
    // Le SortedList qui écoute la liste brute et la trie automatiquement
    private final SortedList<OperationAffichage> operationsTriees =
            new SortedList<>(operationsList);
    private final TableView<OperationAffichage> operationsView = new TableView<>();
    // Mock pour simuler la réponse de la base SQLite
    private final List<OperationAffichage> operationsMoisEnCours = new ArrayList<>();
    private final Map<Long, Compte> mapCompte = new HashMap<>();
    private final JfxMetierInterface jfxMetierInterface;
    private final CalculParMois calculParMois;
    private final CalculDeltaAjustement calculDeltaAjustement;
    private final VirementService virementService;
    private long idNature;
    private YearMonth anneeMoisCourant = YearMonth.now(Clock.systemDefaultZone());

    // FIXME gérer les Virements

    // Le constructeur reçoit directement l'ID
    public DetailNatureStage(final List<Compte> comptes, final long idNature,
                             final List<Nature> natures,
                             final JfxMetierInterface jfxMetierInterface,
                             final CalculParMois calculParMois,
                             final CalculDeltaAjustement calculDeltaAjustement,
                             final VirementService virementService) {
        this.comptes = comptes;
        this.idNature = idNature;
        this.natures = natures;
        this.jfxMetierInterface = jfxMetierInterface;
        this.calculParMois = calculParMois;
        this.calculDeltaAjustement = calculDeltaAjustement;
        this.virementService = virementService;
        mapCompte.putAll(
                comptes.stream().collect(Collectors.toMap(Compte::id, Function.identity())));
        setTitle("Détails par Nature");
        initModality(Modality.APPLICATION_MODAL); // Bloque la fenêtre principale tant qu'elle est
        // ouverte
        // 1. Utilisation d'un BorderPane comme conteneur racine
        final BorderPane root = new BorderPane();
        root.setPadding(new Insets(TOP_RIGHT_BOTTOM_LEFT));
        // 2. Placement de la barre de navigation des mois en haut (TOP)
        final HBox navigateurMois = creerNavigateurMois();
        root.setTop(navigateurMois);

        // 3. Configuration du TableView des opérations au centre
        setupOperationsView();
        root.setCenter(operationsView);

        root.setBottom(creerBarreBas());

        final Scene dialogScene = new Scene(root, WINDOWS_WIDTH, WINDOWS_HEIGHT);
        setScene(dialogScene);
    }

    // Méthode qui construit la barre de navigation
    private HBox creerNavigateurMois() {
        final HBox navBar = new HBox(SPACING);
        navBar.setPadding(new Insets(TOP_RIGHT_BOTTOM_LEFT));
        navBar.setAlignment(Pos.CENTER);
        final Button btnPrevious = new Button("◀ Précédent");
        final Button btnNext = new Button("Suivant ▶");

        final Label lblMonthYear = new Label();
        lblMonthYear.setStyle(FX_FONT_MOIS);

        // Fonction pour mettre à jour le texte du label et recharger les données
        final Runnable updateView = getUpdateViewRunnable(lblMonthYear);

        // Actions des boutons
        btnPrevious.setOnAction(e -> {
            anneeMoisCourant = anneeMoisCourant.minusMonths(1);
            updateView.run();
        });

        btnNext.setOnAction(e -> {
            anneeMoisCourant = anneeMoisCourant.plusMonths(1);
            updateView.run();
        });
        creerNavigateurMoisNature(navBar, btnPrevious, lblMonthYear, btnNext);

        afficherNomDuMois(lblMonthYear);

        return navBar;
    }

    private void setupOperationsView() {
        final TableColumn<OperationAffichage, LocalDate> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().date()));
        colDate.setPrefWidth(PREF_WIDTH_COL);
        final TableColumn<OperationAffichage, Compte> colCompte = new TableColumn<>("Compte");
        colCompte.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(mapCompte.get(data.getValue().id_compte())));
        colCompte.setPrefWidth(PREF_WIDTH);
        colCompte.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(final Compte item, final boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.nom());
                }
            }
        });

        final TableColumn<OperationAffichage, String> colLabel = new TableColumn<>("Libellé");
        colLabel.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().label()));
        colLabel.setPrefWidth(PREF_WIDTH);

        final TableColumn<OperationAffichage, BigDecimal> colMontant = new TableColumn<>("Montant");
        colMontant.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(data.getValue().montant()));
        colMontant.setPrefWidth(PREF_WIDTH_COL);

        formatterColonneMontant(colMontant);

        final TableColumn<OperationAffichage, TypeTransaction> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(data.getValue().typeTransaction()));
        colType.setPrefWidth(PREF_WIDTH_COL);

        final TableColumn<OperationAffichage, TypeFrequence> colFreq =
                new TableColumn<>("Fréquence");
        colFreq.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(data.getValue().typeFrequence()));
        colFreq.setPrefWidth(PREF_WIDTH_COL);

        operationsView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        operationsView.getColumns().add(colDate);
        operationsView.getColumns().add(colLabel);
        operationsView.getColumns().add(colCompte);
        operationsView.getColumns().add(colMontant);
        operationsView.getColumns().add(colType);
        operationsView.getColumns().add(colFreq);
        // Tri par défaut : par date (du plus ancien au plus récent, ou .reversed() pour
        // l'inverse)
        operationsTriees.setComparator(Comparator.comparing(OperationAffichage::date)
                .thenComparing(OperationAffichage::typeTransaction)
                .thenComparing(OperationAffichage::id));
        gererLesInteractions();
        // On associe le SortedList (et non plus la liste brute) au TableView
        operationsView.setItems(operationsTriees);
    }

    private HBox creerBarreBas() {
        final Button btnClose = new Button("Fermer");
        btnClose.setOnAction(e -> close());

        // Un espace flexible ou un espacement fixe entre les boutons
        final HBox bottomBar = new HBox(SPACING, btnClose);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        bottomBar.setPadding(new Insets(TOP_RIGHT_BOTTOM_LEFT));
        return bottomBar;
    }

    private Runnable getUpdateViewRunnable(final Label lblMonthYear) {
        return () -> {
            afficherNomDuMois(lblMonthYear);
            operationsMoisEnCours.clear();
            // Déclenchement du rechargement des données à chaque changement de mois
            chargerOperationsDeNature();
        };
    }

    private void creerNavigateurMoisNature(final HBox navBar, final Button btnPrevious,
                                           final Label lblMonthYear, final Button btnNext) {
        final ComboBox<Nature> natureCombo = new ComboBox<>();
        natureCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(final Nature nature) {
                return nature == null ? "" : nature.libelle(); // Ce qui s'affiche à l'écran
            }

            @Override
            public Nature fromString(final String string) {
                return null; // Non utilisé pour un ComboBox standard non éditable
            }
        });
        natureCombo.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                // 1. Mettre à jour l'ID cible selon l'objet sélectionné
                // (par exemple : targetId = newValue.id();)
                idNature = newValue.id();
                operationsMoisEnCours.clear();
                // 2. Recharger les données du tableau en bas
                chargerOperationsDeNature();
            }
        });
        natureCombo.getItems().addAll(natures);
        final Nature nature = natures.stream().filter(c -> c.id() == idNature).findFirst()
                .orElse(natures.getFirst());
        natureCombo.setValue(nature);
        idNature = nature.id();
        navBar.getChildren()
                .addAll(new Label("Nature:"), natureCombo, btnPrevious, lblMonthYear, btnNext);
    }

    private void afficherNomDuMois(final Label lblMonthYear) {
        // Formatage lisible en français (ex: "novembre 2026")
        final String monthName =
                anneeMoisCourant.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        lblMonthYear.setText(
                monthName.substring(0, 1).toUpperCase() + monthName.substring(1) + " " +
                        anneeMoisCourant.getYear());
    }

    private void formatterColonneMontant(
            final TableColumn<OperationAffichage, BigDecimal> colMontant) {
        // Formatter pour forcer 2 décimales et utiliser la virgule française
        colMontant.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(final BigDecimal montant, final boolean empty) {
                super.updateItem(montant, empty);
                if (empty || montant == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(OutilsJfx.decimalFormat().format(montant));
                    final OperationAffichage row = getTableView().getItems().get(getIndex());

                    // Vérification si c'est une Perequation (par son type)
                    if (row.typeTransaction() == TypeTransaction.PEREQUATION) {
                        setStyle(FX_STYLE_PEREQUATION);
                    } else if (row.typeTransaction() == TypeTransaction.DEPENSE) {
                        setStyle(FX_STYLE_DEPENSE);
                    } else if (row.typeTransaction() == TypeTransaction.INTERET) {
                        setStyle(FX_STYLE_INTERET);
                    } else {
                        setStyle(FX_STYLE_DEFAULT_RECETTE);
                    }
                }
            }
        });
    }

    private void gererLesInteractions() {
        // 1. Gestion du double-clic (Édition) et du clic droit (Menu contextuel)
        operationsView.setRowFactory(tv -> {
            final TableRow<OperationAffichage> row = new TableRow<>();
            // Création du menu contextuel
            final ContextMenu contextMenu = new ContextMenu();
            final MenuItem editItem = new MenuItem("Modifier");
            final MenuItem deleteItem = new MenuItem("Supprimer");
            final MenuItem duplicateItem = new MenuItem("Dupliquer");

            duplicateItem.setOnAction(e -> {
                if (!row.isEmpty()) {
                    handleEditOrAddOperation(row.getItem(), true);
                }
            });
            editItem.setOnAction(e -> {
                if (!row.isEmpty()) {
                    handleEditOrAddOperation(row.getItem(), false);
                }
            });

            deleteItem.setOnAction(e -> {
                if (!row.isEmpty()) {
                    handleDeleteOperation(row.getItem());
                }
            });

            contextMenu.getItems().addAll(editItem, new SeparatorMenuItem(),
             duplicateItem,       new SeparatorMenuItem(), deleteItem);

            // N'affiche le menu contextuel que sur les lignes non vides
            row.contextMenuProperty()
                    .bind(Bindings.when(row.emptyProperty()).then((ContextMenu) null)
                            .otherwise(contextMenu));
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    final OperationAffichage rowData = row.getItem();
                    handleEditOrAddOperation(rowData, false);
                }
            });
            return row;
        });
        // 2. Gestion de la touche Supprimer (DELETE / BACK_SPACE) au clavier
        operationsView.setOnKeyPressed(event -> {
            final OperationAffichage selectedRow =
                    operationsView.getSelectionModel().getSelectedItem();
            if (selectedRow != null &&
                    (event.getCode() == KeyCode.DELETE || event.getCode() == KeyCode.BACK_SPACE)) {
                handleDeleteOperation(selectedRow);
            } else if (event.getCode() == KeyCode.ESCAPE) {
                operationsView.getSelectionModel().clearSelection();
            } else if (event.isShortcutDown() && event.getCode() == KeyCode.D &&
                    selectedRow != null && !isPerequationOuInteret(selectedRow)) {
                handleEditOrAddOperation(selectedRow, true);
            }

            event.consume();
        });
    }

    private void chargerOperationsDeNature() {
        final LocalDate startDate = anneeMoisCourant.atDay(1);
        final LocalDate endDate = anneeMoisCourant.atEndOfMonth();
        // 💡 Via repository :
        final List<OperationAffichage> operationAffichages =
                calculParMois.genererListeOperationsPourNature(idNature, startDate, endDate);
        // Mise à jour de l'ObservableList : le TableView se rafraîchit tout seul
        operationsList.setAll(operationAffichages);
    }

    private void handleEditOrAddOperation(final OperationAffichage operationToEdit,
                                          final boolean duplicate) {
        // Ouvre le dialogue en mode édition en lui passant l'opération existante
        if (isPerequationOuInteret(operationToEdit)) {
            final Perequation perequation = operationToEdit.transformePerequation();
            if (perequation.isAutomatique()) {
                OutilsJfx.showAlert("Modification d'une Péréquation",
                        "Impossible de modifier une " + "Péréquation automatique");
                return;
            }
            final PerequationDialog dialog =
                    new PerequationDialog(this, operationToEdit.id_compte(), perequation, comptes, dateParDefautPourMoisCourant());
            dialog.showAndWait().ifPresent(updatedOperation -> {
                // 1. Mise à jour en base de données via le repository
                final OperationAffichage finalOp =
                        jfxMetierInterface.mettteAJourOuInsertionPerequation(operationToEdit,
                                updatedOperation);
                if (finalOp != null) {
                    operationsMoisEnCours.add(finalOp);
                } else {
                    final OperationAffichage select =
                            operationsView.getSelectionModel().getSelectedItem();
                    final int index = operationsMoisEnCours.indexOf(select);
                    final OperationAffichage updated =
                            updatedOperation.type().equals(TypeTransaction.INTERET) ?
                                    updatedOperation.transformeInteret() :
                                    updatedOperation.transformePerequation();
                    if (index >= 0) {
                        operationsMoisEnCours.set(index, updated);
                    } else {
                        operationsMoisEnCours.add(updated);
                    }
                }
                calculDeltaAjustement.invalideDeltaCompte(updatedOperation.id_compte(),
                        updatedOperation.date());
                // 2. Rechargement du mois : recalcule les soldes linéaires et met à jour
                // l'affichage
                chargerOperationsDeNature();
            });

        } else {
            final OperationDialog dialog =
                    new OperationDialog(this, comptes, natures, operationToEdit.id_compte(),
                            idNature, operationToEdit, duplicate, dateParDefautPourMoisCourant());

            dialog.showAndWait().ifPresent(updatedOperation -> {
                // 1. Mise à jour en base de données via le repository
                final OperationAffichage finalOp =
                        jfxMetierInterface.mettteAJourOperationOuInsertion(operationToEdit,
                                updatedOperation);
                if (finalOp != null) {
                    operationsMoisEnCours.add(finalOp);
                } else {
                    final OperationAffichage select =
                            operationsView.getSelectionModel().getSelectedItem();
                    final int index = operationsMoisEnCours.indexOf(select);
                    if (index >= 0) {
                        operationsMoisEnCours.set(index, updatedOperation);
                    } else {
                        operationsMoisEnCours.add(updatedOperation);
                    }
                }
                calculDeltaAjustement.invalideDeltaCompte(updatedOperation.id_compte(),
                        updatedOperation.date());
                // 2. Rechargement du mois : recalcule les soldes linéaires et met à jour
                // l'affichage
                chargerOperationsDeNature();
            });
        }
    }

    private void handleDeleteOperation(final OperationAffichage operationToDelete) {
        final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(this);
        alert.setTitle("Suppression d'une opération");
        alert.setHeaderText("Confirmer la suppression");
        alert.setContentText(
                "Voulez-vous vraiment supprimer l'opération : « " + operationToDelete.label() +
                        " »  de " + operationToDelete.montant() + " ?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                final boolean isPerequationInteret = isPerequationOuInteret(operationToDelete);
                // 1. Suppression effective en base de données via le repository
                if (!isPerequationInteret) {
                    if (!operationToDelete.typeFrequence().equals(TypeFrequence.UNIQUE)) {
                        if (!handleDeleteOperationRecurrente(operationToDelete)) {
                            // Refusé par l'utilisateur
                            return;
                        }
                    } else {
                        jfxMetierInterface.supprimerOperation(operationToDelete.id());
                    }
                } else {
                    jfxMetierInterface.supprimerPerequationOuInteret(operationToDelete.id());
                }
                // Suppression des Perequations et Interets à compter de cette date
                jfxMetierInterface.supprimerInteretsEtPerequationsDuLendemain(
                        operationToDelete.id_compte(), operationToDelete.debut());
                // 2. Rechargement du mois :
                if (!operationToDelete.typeFrequence().equals(TypeFrequence.UNIQUE) &&
                        operationToDelete.id() != ID_EMPTY) {
                    final List<OperationAffichage> toDelete = operationsMoisEnCours.stream()
                            .filter(o -> o.id() == operationToDelete.id()).toList();
                    operationsMoisEnCours.removeAll(toDelete);
                } else {
                    operationsMoisEnCours.remove(operationToDelete);
                }
                calculDeltaAjustement.invalideDeltaCompte(operationToDelete.id_compte(),
                        operationToDelete.date());
                chargerOperationsDeNature();
            }
        });
    }

    private boolean isPerequationOuInteret(final OperationAffichage operationAffichage) {
        return operationAffichage.typeTransaction().equals(TypeTransaction.PEREQUATION) ||
                operationAffichage.typeTransaction().equals(TypeTransaction.INTERET);
    }

    private boolean handleDeleteOperationRecurrente(final OperationAffichage operationToDelete) {
        final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        // Récupération dynamique de la fenêtre parente (Stage) depuis la vue actuelle (cette VBox)
        if (getScene() != null && getScene().getWindow() != null) {
            alert.initOwner(getScene().getWindow());
        }
        alert.setTitle("Suppression d'une opération récurrente");
        alert.setHeaderText("Confirmer la suppression de l'opération récurrente « " +
                operationToDelete.label() + " »");
        alert.setContentText(
                "Attention : cette action supprimera également toutes les opérations associées " +
                        "passées ou futures et rechargera en conséquence le budget de ce compte.");

        final Optional<ButtonType> bouton = alert.showAndWait();
        if (bouton.isPresent() && bouton.get().equals(ButtonType.OK)) {
            // Suppression des Perequations et Interets à compter de cette date
            jfxMetierInterface.supprimerOperationsRecurrentes(operationToDelete);
            return true;
        }
        return false;
    }
    private LocalDate dateParDefautPourMoisCourant() {
        final LocalDate aujourdHui = LocalDate.now(Clock.systemDefaultZone());
        final YearMonth moisActuel = YearMonth.from(aujourdHui);

        if (anneeMoisCourant.equals(moisActuel)) {
            // Si on consulte le mois en cours, garder la date du jour est souvent le plus naturel
            return aujourdHui;
        }
        // Sinon, proposer le 1er du mois consulté (ou aujourd'hui clampé à la fin du mois)
        return anneeMoisCourant.atDay(1);
    }
}
