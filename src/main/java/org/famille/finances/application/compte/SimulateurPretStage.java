package org.famille.finances.application.compte;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TauxInteret;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.outils.GestionEuros;
import org.famille.finances.metier.usecase.CalculPretBancaire;
import org.famille.finances.metier.usecase.CalculPretBancaire.ModeCalculPret;
import org.famille.finances.metier.usecase.CalculPretBancaire.ResultatSimulationPret;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.Consumer;

public class SimulateurPretStage extends Stage {

    public SimulateurPretStage(final Window proprietaire, final Consumer<Compte> onCreerEmprunt) {
        initModality(Modality.WINDOW_MODAL);
        if (proprietaire != null) {
            initOwner(proprietaire);
        }
        setTitle("Simulateur de prêt bancaire");

        final ComboBox<ModeCalculPret> modeBox = new ComboBox<>();
        modeBox.getItems().addAll(ModeCalculPret.values());
        modeBox.setValue(ModeCalculPret.MENSUALITE);

        final TextField nomField = new TextField("Nouvel emprunt");
        final TextField capitalField = new TextField("150000");
        final TextField mensualiteField = new TextField("800");
        final TextField tauxField = new TextField("3.5");
        final TextField dureeField = new TextField("240");
        final TextField decalageField = new TextField("0");
        final DatePicker datePretPicker =
                OutilsJfx.creerDatePicker(LocalDate.now(Clock.systemDefaultZone()));

        final Label resultatLabel = new Label();
        resultatLabel.setWrapText(true);

        final Button calculerBtn = new Button("Calculer");
        final Button creerBtn = new Button("Créer compte Emprunt");
        final Button fermerBtn = new Button("Fermer");

        final ResultatSimulationPret[] dernierResultat = new ResultatSimulationPret[1];

        final Runnable recalculer = () -> {
            final ModeCalculPret mode = modeBox.getValue();
            final BigDecimal cap = parseDecimal(capitalField.getText());
            final BigDecimal mens = parseDecimal(mensualiteField.getText());
            final BigDecimal taux = parseDecimal(tauxField.getText());
            final int duree = parseInt(dureeField.getText());
            final int diff = Math.max(0, parseInt(decalageField.getText()));
            final LocalDate datePret =
                    datePretPicker.getValue() != null ? datePretPicker.getValue() :
                            LocalDate.now(Clock.systemDefaultZone());

            final ResultatSimulationPret res = switch (mode) {
                case MENSUALITE ->
                        CalculPretBancaire.calculerMensualite(cap, taux, duree, diff, datePret);
                case CAPITAL ->
                        CalculPretBancaire.calculerCapital(mens, taux, duree, diff, datePret);
                case DUREE -> CalculPretBancaire.calculerDuree(cap, mens, taux, diff, datePret);
            };
            dernierResultat[0] = res;
            if (!res.valide()) {
                resultatLabel.setText("Erreur : " + res.messageErreur());
                creerBtn.setDisable(true);
            } else {
                resultatLabel.setText(
                        "Capital emprunté : " + GestionEuros.formaterEuros(res.capitalEmprunte()) +
                                "\n" + "Différé : " +
                                res.decalageMois() + " mois (intérêts différé : " +
                                GestionEuros.formaterEuros(res.interetsDiffere()) + ")\n" +
                                "Mensualité estimée : " +
                                GestionEuros.formaterEuros(res.mensualite()) + "\n" + "Durée : " +
                                res.dureeMois() +
                                " mois\n" + "Intérêts cumulés (hors assur.) : " +
                                GestionEuros.formaterEuros(res.totalInterets()) + "\n" +
                                "Total remboursé : " +
                                GestionEuros.formaterEuros(res.totalRembourse()) + "\n" +
                                "1er remboursement : " +
                                formatDate(res.datePremierRemboursement()) + " | Fin : " +
                                formatDate(res.dateFinEstimee()));
                creerBtn.setDisable(false);
            }
        };

        calculerBtn.setOnAction(e -> recalculer.run());
        modeBox.setOnAction(e -> recalculer.run());
        creerBtn.setOnAction(e -> {
            final ResultatSimulationPret res = dernierResultat[0];
            if (res != null && res.valide() && onCreerEmprunt != null) {
                final String nom =
                        nomField.getText() == null || nomField.getText().isBlank() ? "Emprunt" :
                                nomField.getText().trim();
                final TreeMap<LocalDate, TauxInteret> tauxMap = new TreeMap<>();
                if (res.tauxAnnuelPct() != null &&
                        res.tauxAnnuelPct().compareTo(BigDecimal.ZERO) > 0) {
                    tauxMap.put(res.datePret(),
                            new TauxInteret(0L, 0L, res.datePret(), res.tauxAnnuelPct()));
                }
                final Compte compte =
                        new Compte(0L, nom, res.capitalEmprunte().negate(), res.datePret(),
                                TypeCompte.EMPRUNT, tauxMap);
                onCreerEmprunt.accept(compte);
                close();
            }
        });
        fermerBtn.setOnAction(e -> close());

        final GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Mode de calcul :"), modeBox);
        grid.addRow(1, new Label("Nom du prêt :"), nomField);
        grid.addRow(2, new Label("Capital (€) :"), capitalField);
        grid.addRow(3, new Label("Mensualité (€) :"), mensualiteField);
        grid.addRow(4, new Label("Taux annuel (%) :"), tauxField);
        grid.addRow(5, new Label("Durée (mois) :"), dureeField);
        grid.addRow(6, new Label("Date du prêt :"), datePretPicker);
        grid.addRow(7, new Label("Différé (mois) :"), decalageField);

        final HBox actions = new HBox(8, calculerBtn, creerBtn, fermerBtn);
        final VBox root = new VBox(10, grid, actions, new Separator(), resultatLabel);
        root.setPadding(new Insets(14));

        recalculer.run();
        setScene(new Scene(root, 460, 480));
    }

    private static BigDecimal parseDecimal(final String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException _) {
            return BigDecimal.ZERO;
        }
    }

    private static int parseInt(final String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    private static String formatDate(final LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE));
    }
}
