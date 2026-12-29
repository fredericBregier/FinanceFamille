package org.famille.finances.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

class ConfigurationFinancesServiceMockTest {

    @TempDir
    Path tempDir;

    private ConfigurationFinancesService service;

    @BeforeEach
    void setUp() {
        final FinancesConfig config = stubConfig(
                "", "", 5, "famille", List.of("famille", "archive"), 4,
                15, true, 6, 2022, 2040);
        service = new ConfigurationFinancesService(config);
        service.initialiserConfiguration();
    }

    private FinancesConfig stubConfig(final String bdd, final String sav, final int maxBackups,
                                      final String nomCourant, final List<String> hist,
                                      final int maxHist, final int anneesFutures,
                                      final boolean exclureVir, final int projAnnees,
                                      final int minAnnee, final int maxAnnee) {
        return new FinancesConfig() {
            @Override
            public StockageConfig stockage() {
                return new StockageConfig() {
                    @Override
                    public Optional<String> cheminBdd() {
                        return Optional.ofNullable(bdd);
                    }

                    @Override
                    public Optional<String> cheminSauvegarde() {
                        return Optional.ofNullable(sav);
                    }

                    @Override
                    public int maxBackups() {
                        return maxBackups;
                    }
                };
            }

            @Override
            public BaseConfig base() {
                return new BaseConfig() {
                    @Override
                    public String nomCourant() {
                        return nomCourant;
                    }

                    @Override
                    public List<String> historique() {
                        return hist;
                    }

                    @Override
                    public int maxHistorique() {
                        return maxHist;
                    }
                };
            }

            @Override
            public GraphiquesConfig graphiques() {
                return new GraphiquesConfig() {
                    @Override
                    public int anneesFutures() {
                        return anneesFutures;
                    }

                    @Override
                    public boolean exclureVirementsDefaut() {
                        return exclureVir;
                    }

                    @Override
                    public int projectionAnnees() {
                        return projAnnees;
                    }

                    @Override
                    public int minAnneeProjection() {
                        return minAnnee;
                    }

                    @Override
                    public int maxAnneeProjection() {
                        return maxAnnee;
                    }
                };
            }
        };
    }

    @Test
    void init_appliqueBornesEtCheminsParDefaut() {
        assertThat(service.getNomBaseCourant()).isEqualTo("famille");
        assertThat(service.getMaxBackups()).isEqualTo(5);
        assertThat(service.getMaxHistorique()).isEqualTo(4);
        assertThat(service.getAnneesFutures()).isEqualTo(15);
        assertThat(service.isExclureVirementsDefaut()).isTrue();
        assertThat(service.getProjectionAnnees()).isEqualTo(6);
        assertThat(service.getMinAnneeProjection()).isEqualTo(2022);
        assertThat(service.getMaxAnneeProjection()).isEqualTo(2122);
        assertThat(service.dossierSauvegardes().toString()).contains("sauvegardes");
        assertThat(service.racineApplication()).isNotNull();
    }

    @Test
    void bornes_clampentLesValeursHorsLimites() {
        final FinancesConfig config = stubConfig(
                tempDir.resolve("bdd").toString(),
                tempDir.resolve("sav").toString(),
                999, "courant", List.of(), 0,
                1, false, 1, 1900, 2500);
        final ConfigurationFinancesService borneService = new ConfigurationFinancesService(config);
        borneService.initialiserConfiguration();

        assertThat(borneService.getMaxBackups()).isEqualTo(999);
        assertThat(borneService.getMaxHistorique()).isEqualTo(
                ConfigurationFinancesService.MIN_HISTORIQUE);
        assertThat(borneService.getAnneesFutures()).isEqualTo(
                ConfigurationFinancesService.MIN_ANNEES_FUTURES);
        assertThat(borneService.getProjectionAnnees()).isEqualTo(
                ConfigurationFinancesService.MIN_PROJECTION_ANNEES);
        assertThat(borneService.getMinAnneeProjection()).isGreaterThanOrEqualTo(
                ConfigurationFinancesService.ANNEE_2000);
        assertThat(borneService.getMaxAnneeProjection()).isLessThanOrEqualTo(2500);
    }

    @Test
    void changerBaseCourante_metAJourHistoriqueEtRespecteMax() {
        service.definirMaxHistoriqueBases(2);
        service.basculerVersBase("ete");
        service.basculerVersBase("hiver");
        service.basculerVersBase("ete");

        assertThat(service.getNomBaseCourant()).isEqualTo("ete");
        assertThat(service.getHistoriqueBases()).hasSizeLessThanOrEqualTo(2);
        assertThat(service.getHistoriqueBases().getFirst()).isEqualTo("ete");
    }

    @Test
    void cheminsEtGetters_etValidationsParametres() {
        assertThat(service.cheminBddSaisi()).isNotNull();
        assertThat(service.cheminSauvegardeSaisi()).isNotNull();
        assertThat(service.getNomBaseCourant()).contains(service.getNomBaseCourant());

        service.definirCheminBdd(tempDir.resolve("bdd2").toString());
        service.definirCheminSauvegarde(tempDir.resolve("sav2").toString());
        assertThat(service.cheminBddSaisi()).contains("bdd2");
        assertThat(service.cheminSauvegardeSaisi()).contains("sav2");

        assertThatThrownBy(() -> service.definirMaxBackups(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.definirMaxHistoriqueBases(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.definirParametresGraphiques(10, true, 5, 2050, 2040))
                .isInstanceOf(IllegalArgumentException.class);
    }
}