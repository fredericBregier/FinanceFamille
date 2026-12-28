package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatistiquesDepensesNatureServiceTest {

    @Mock
    private CalculParMois calculParMois;

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    private StatistiquesDepensesNatureService service;

    @BeforeEach
    void setUp() {
        service = new StatistiquesDepensesNatureService(calculParMois, jfxMetierInterface);
    }

    @Test
    void calculerDepensesAnnuellesParNature_retourneVideSiAucunCompte() {
        final Compte compte = new Compte(1L, "Courant", BigDecimal.ZERO,
                LocalDate.of(2025, 1, 1), TypeCompte.COURANT, new TreeMap<>());
        when(jfxMetierInterface.listerComptes()).thenReturn(List.of());

        final Map<String, BigDecimal> res =
                service.calculerDepensesAnnuellesParNature(2025, compte, true);

        assertThat(res).isEmpty();
    }

    @Test
    void invaliderEtViderCache_neLevePasException() {
        service.invaliderCacheCompte(1L);
        service.viderCache();
    }
}
