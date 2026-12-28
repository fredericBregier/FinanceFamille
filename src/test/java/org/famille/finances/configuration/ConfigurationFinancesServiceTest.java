package org.famille.finances.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfigurationFinancesServiceTest {

    @Mock
    private FinancesConfig config;

    @Mock
    private FinancesConfig.StockageConfig stockage;

    @Mock
    private FinancesConfig.BaseConfig base;

    @Mock
    private FinancesConfig.GraphiquesConfig graphiques;

    private ConfigurationFinancesService service;

    @BeforeEach
    void setUp() {
        when(config.stockage()).thenReturn(stockage);
        when(config.base()).thenReturn(base);
        when(config.graphiques()).thenReturn(graphiques);
        when(stockage.cheminBdd()).thenReturn(Optional.empty());
        when(stockage.cheminSauvegarde()).thenReturn(Optional.empty());
        when(stockage.maxBackups()).thenReturn(10);
        when(base.nomCourant()).thenReturn("finances");
        when(base.historique()).thenReturn(List.of("finances"));
        when(base.maxHistorique()).thenReturn(10);
        when(graphiques.anneesFutures()).thenReturn(30);
        when(graphiques.exclureVirementsDefaut()).thenReturn(true);
        when(graphiques.projectionAnnees()).thenReturn(5);
        when(graphiques.minAnneeProjection()).thenReturn(2020);
        when(graphiques.maxAnneeProjection()).thenReturn(2120);

        service = new ConfigurationFinancesService(config);
    }

    @Test
    void valeursParDefaut_sontChargees() {
        assertThat(service.getNomBaseCourant()).isEqualTo("finances");
        assertThat(service.getMaxBackups()).isEqualTo(10);
        assertThat(service.getAnneesFutures()).isEqualTo(30);
        assertThat(service.isExclureVirementsDefaut()).isTrue();
    }

    @Test
    void definirParametres_metAJourLaConfigurationEnMemoire() {
        service.definirMaxBackups(25);
        service.definirMaxHistoriqueBases(15);
        service.definirParametresGraphiques(10, false, 3, 2022, 2150);

        assertThat(service.getMaxBackups()).isEqualTo(25);
        assertThat(service.getMaxHistorique()).isEqualTo(15);
        assertThat(service.getAnneesFutures()).isEqualTo(10);
        assertThat(service.isExclureVirementsDefaut()).isFalse();
        assertThat(service.getProjectionAnnees()).isEqualTo(5);
        assertThat(service.getMinAnneeProjection()).isEqualTo(2022);
        assertThat(service.getMaxAnneeProjection()).isEqualTo(2150);
    }
}
