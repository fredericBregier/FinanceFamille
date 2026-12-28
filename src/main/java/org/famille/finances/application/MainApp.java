package org.famille.finances.application;

import io.quarkiverse.fx.FxPostStartupEvent;
import io.quarkus.logging.Log;
import io.quarkus.runtime.Quarkus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.famille.finances.application.compte.CompteView;
import org.famille.finances.application.compte.SimulateurPretStage;
import org.famille.finances.application.configuration.DialogueConfiguration;
import org.famille.finances.application.configuration.PreferencesFenetreJfx;
import org.famille.finances.application.configuration.SauvegardeDialogue;
import org.famille.finances.application.nature.NatureView;
import org.famille.finances.application.projection.ProjectionsView;
import org.famille.finances.application.projection.RepartitionDepensesView;
import org.famille.finances.application.transverse.CalculatriceSoldeDialog;
import org.famille.finances.application.transverse.OutilsJfx;
import org.famille.finances.backend.ExportJsonService;
import org.famille.finances.backend.ImportJsonService;
import org.famille.finances.backend.ServiceSauvegardeH2;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.configuration.FinancesConfig;
import org.famille.finances.configuration.RedemarrageApplicationService;
import org.famille.finances.configuration.SauvegardeConfigurationService;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.famille.finances.metier.usecase.GestionCache;

@ApplicationScoped
public class MainApp {
    public static final String MAIN_WINDOW = "main-window";
    public static final String JSON_EXTENSION = ".json";
    static final String INLINE_CSS = """
                .toggle-button {
                    -fx-background-color: #2c3e50;
                    -fx-text-fill: #ecf0f1;
                    -fx-alignment: CENTER-LEFT;
                    -fx-padding: 10 15;
                    -fx-cursor: hand;
                }
                .toggle-button:hover {
                    -fx-background-color: #34495e;
                }
                .toggle-button:selected {
                    -fx-background-color: #1abc9c; /* Couleur active/sélectionnée */
                    -fx-font-weight: bold;
                }
            """;
    private final CompteView compteView;
    private final NatureView natureView;
    private final ProjectionsView projectionsView;
    private final ServiceSauvegardeH2 serviceSauvegardeH2;
    private final RepartitionDepensesView repartitionDepensesView;
    private final ConfigurationFinancesService configurationFinancesService;
    private final SauvegardeConfigurationService sauvegardeConfigurationService;
    private final RedemarrageApplicationService redemarrageApplicationService;
    private final FinancesConfig financesConfig;
    private final ExportJsonService exportJsonService;
    private final ImportJsonService importJsonService;
    private final JfxMetierInterface jfxMetierInterface;
    private final GestionCache gestionCache;

    private CalculatriceSoldeDialog calculatriceDialog;

    public MainApp(final CompteView compteView, final NatureView natureView,
                   final ProjectionsView projectionsView,
                   final ServiceSauvegardeH2 serviceSauvegardeH2,
                   final RepartitionDepensesView repartitionDepensesView,
                   final ConfigurationFinancesService configurationFinancesService,
                   final SauvegardeConfigurationService sauvegardeConfigurationService,
                   final RedemarrageApplicationService redemarrageApplicationService,
                   final FinancesConfig financesConfig, final ExportJsonService exportJsonService,
                   final ImportJsonService importJsonService,
                   final JfxMetierInterface jfxMetierInterface, final GestionCache gestionCache) {
        this.compteView = compteView;
        this.projectionsView = projectionsView;
        this.natureView = natureView;
        this.serviceSauvegardeH2 = serviceSauvegardeH2;
        this.repartitionDepensesView = repartitionDepensesView;
        this.configurationFinancesService = configurationFinancesService;
        this.sauvegardeConfigurationService = sauvegardeConfigurationService;
        this.redemarrageApplicationService = redemarrageApplicationService;
        this.financesConfig = financesConfig;
        this.exportJsonService = exportJsonService;
        this.importJsonService = importJsonService;
        this.jfxMetierInterface = jfxMetierInterface;
        this.gestionCache = gestionCache;
    }

    void onPostStartup(@Observes final FxPostStartupEvent event) {
        final Stage stage = event.getPrimaryStage();
        start(stage);
    }

    public void start(final Stage primaryStage) {
        // --- 1. Conteneur principal (Le Squelette / MainLayout) ---
        final BorderPane root = new BorderPane();

        // --- 2. Barre latérale (Menu de gauche) ---
        final VBox sidebar = new VBox(OutilsJfx.SPACING);
        sidebar.setPadding(new Insets(OutilsJfx.TOP_RIGHT_BOTTOM_LEFT));
        sidebar.setPrefWidth(
                OutilsJfx.PREF_WIDTH); // Ajuste selon tes préférences (ex: 200 à 250px)

        sidebar.getStylesheets()
                .add("data:text/css;charset=utf-8," + INLINE_CSS.replace("\n", " "));
        // 1. Groupe de navigation de la sidebar
        final ToggleGroup navGroup = new ToggleGroup();

        final ToggleButton btnNavComptes = new ToggleButton("📁 Comptes & Opérations");
        final ToggleButton btnNavNatures = new ToggleButton("📁 Natures & Opérations");
        final ToggleButton btnNavProjection = new ToggleButton("📈 Projections");
        final ToggleButton btnNavRepartition = new ToggleButton("🥧 Répartition dépenses");

        btnNavComptes.setToggleGroup(navGroup);
        btnNavNatures.setToggleGroup(navGroup);
        btnNavProjection.setToggleGroup(navGroup);
        btnNavRepartition.setToggleGroup(navGroup);

        btnNavComptes.setSelected(true); // Vue par défaut au démarrage

        final Button btnNouveauCompte = MainAppExportSupport.createMenuButton("➕ Gérer Compte");
        final Button btnNouveauNature = MainAppExportSupport.createMenuButton("➕ Gérer Nature");
        final Button btnSauvegardes =
                MainAppExportSupport.createMenuButton("💾 Sauvegarde & Échanges");
        final Button btnQuitter = MainAppExportSupport.createMenuButton("Quitter");
        final Button btnChangerConfiguration =
                MainAppExportSupport.createMenuButton("Changer Configuration");
        final Button btnCalculatrice =
                MainAppExportSupport.createMenuButton("🧮 Calculatrice (+/-)");
        final Button btnSimulateurPret =
                MainAppExportSupport.createMenuButton("🏦 Simulateur " + "Prêt");

        btnNavComptes.setMaxWidth(Double.MAX_VALUE);
        btnNavNatures.setMaxWidth(Double.MAX_VALUE);
        btnNavProjection.setMaxWidth(Double.MAX_VALUE);
        btnNavRepartition.setMaxWidth(Double.MAX_VALUE);

        btnNouveauCompte.disableProperty().bind(btnNavComptes.selectedProperty().not());
        btnNouveauNature.disableProperty().bind(btnNavNatures.selectedProperty().not());

        sidebar.getChildren()
                .addAll(new Label("Navigation"), btnNavComptes, btnNavNatures, btnNavProjection,
                        btnNavRepartition, new Separator(), new Label("Actions"), btnNouveauCompte,
                        btnNouveauNature, btnCalculatrice, btnSimulateurPret, new Separator(),
                        btnSauvegardes, new Separator(), btnChangerConfiguration, btnQuitter);
        root.setLeft(sidebar);

        // --- 3. Instanciation des différentes vues ---
        final VBox comptesVBox = compteView.afficherComptesView();
        final VBox naturesVBox = natureView.afficherNaturesView();
        final VBox projectionsVBox = projectionsView.creerProjectionsView();
        final BorderPane repartitionPane = repartitionDepensesView.creerRepartitionView();

        // Vue par défaut au démarrage de l'application
        root.setCenter(comptesVBox);

        // --- 4. Gestion des actions du menu (Basculement de vues) ---
        navGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                // Empêche la désélection : force le retour à l'ancien bouton
                oldToggle.setSelected(true);
                return;
            }
            if (newToggle == btnNavComptes) {
                compteView.refresh();
                root.setCenter(comptesVBox);
            } else if (newToggle == btnNavNatures) {
                natureView.refresh();
                root.setCenter(naturesVBox);
            } else if (newToggle == btnNavProjection) {
                projectionsView.refresh();
                root.setCenter(projectionsVBox); // Ton écran de graphisme
            } else if (newToggle == btnNavRepartition) {
                repartitionDepensesView.rafraichirGraphique();
                root.setCenter(repartitionPane);
            }
        });

        // Le 3ème bouton ouvre une fenêtre modale (pop-up)
        btnNouveauCompte.setOnAction(e -> compteView.gererAjoutCompte(primaryStage));
        btnNouveauNature.setOnAction(e -> natureView.gererAjoutNature(primaryStage));
        final MainAppExchangeController exchangeController =
                new MainAppExchangeController(serviceSauvegardeH2, configurationFinancesService,
                        exportJsonService, importJsonService, gestionCache, () -> {
                    compteView.refresh();
                    natureView.refresh();
                    projectionsView.refresh();
                    repartitionDepensesView.rafraichirGraphique();
                });
        btnSauvegardes.setOnAction(e -> new SauvegardeDialogue(primaryStage,
                () -> exchangeController.ouvrirPopupExportZip(btnSauvegardes),
                () -> exchangeController.ouvrirPopupExportSql(btnSauvegardes),
                () -> exchangeController.ouvrirPopupImportSql(btnSauvegardes),
                () -> exchangeController.ouvrirPopupExportJson(primaryStage),
                () -> exchangeController.ouvrirPopupImportJson(primaryStage,
                        btnSauvegardes)).showAndWait());
        btnQuitter.setOnAction(e -> quitterApplication(primaryStage));
        btnChangerConfiguration.setOnAction(e -> changerConfiguration(primaryStage));
        btnCalculatrice.setOnAction(e -> ouvrirCalculatrice(primaryStage));
        btnSimulateurPret.setOnAction(e -> new SimulateurPretStage(primaryStage, compte -> {
            jfxMetierInterface.creerCompte(compte);
            compteView.refresh();
        }).showAndWait());

        // --- 5. Configuration de la fenêtre principale (Stage) ---
        final Scene scene = new Scene(root, OutilsJfx.WINDOWS_WIDTH, OutilsJfx.WINDOWS_HEIGHT);
        primaryStage.setTitle("Finances Famille");
        primaryStage.setScene(scene);

        controleTaille(primaryStage);

        primaryStage.show();
    }

    // --- Méthode utilitaire pour styliser les boutons du menu ---


    private synchronized void quitterApplication(final Stage primaryStage) {
        if (primaryStage != null) {
            primaryStage.hide();
        }
        PreferencesFenetreJfx.sauvegarderTaille(primaryStage, MAIN_WINDOW);
        Log.debugf("Exit");
        Quarkus.asyncExit();
    }

    private void changerConfiguration(final Stage primaryStage) {
        final Runnable nettoyage = () -> {
            if (jfxMetierInterface != null) {
                jfxMetierInterface.forcerNettoyagePerequationsAutomatiques();
            }
            gestionCache.viderCache();
        };
        new DialogueConfiguration(primaryStage, financesConfig, configurationFinancesService,
                sauvegardeConfigurationService, redemarrageApplicationService,
                nettoyage).showAndWait();
    }

    private void ouvrirCalculatrice(final Stage primaryStage) {
        if (calculatriceDialog == null) {
            calculatriceDialog = new CalculatriceSoldeDialog(primaryStage, null);
        }
        if (!calculatriceDialog.isShowing()) {
            calculatriceDialog.show();
        }
        calculatriceDialog.toFront();
    }

    private void controleTaille(final Stage primaryStage) {
        PreferencesFenetreJfx.restaurerTaille(primaryStage, MAIN_WINDOW);

        primaryStage.setOnCloseRequest(event -> {
            event.consume();
            PreferencesFenetreJfx.sauvegarderTaille(primaryStage, MAIN_WINDOW);
            Quarkus.asyncExit();
        });
    }

}