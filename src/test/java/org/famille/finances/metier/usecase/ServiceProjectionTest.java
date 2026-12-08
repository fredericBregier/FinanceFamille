package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.PointProjectionMensuel;
import org.famille.finances.metier.dto.TauxInteret;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceProjectionTest {

    @Mock
    private CalculParMois mockCalculParMois;
    @Mock
    private JfxMetierInterface mockJfxMetierInterface;

    private ServiceProjection serviceProjectionUnderTest;

    @BeforeEach
    void setUp() {
        serviceProjectionUnderTest =
                new ServiceProjection(mockCalculParMois, mockJfxMetierInterface);
    }

    @Test
    void testProjeterSoldesDebutMois() {
        // Setup
        final List<PointProjectionMensuel> expectedResult =
                List.of(new PointProjectionMensuel(0L, "nom", YearMonth.of(2020, Month.JANUARY),
                        LocalDate.of(2020, 1, 1), new BigDecimal("0.00")));

        // Configure JfxMetierInterface.listerComptes(...).
        final List<Compte> comptes =
                List.of(new Compte(0L, "nom", new BigDecimal("0.00"), LocalDate.of(2020, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>(Map.ofEntries(
                        Map.entry(LocalDate.of(2020, 1, 1),
                                new TauxInteret(0L, 0L, LocalDate.of(2020, 1, 1),
                                        new BigDecimal("0.00")))))));
        when(mockJfxMetierInterface.listerComptes()).thenReturn(comptes);

        // Configure JfxMetierInterface.listerPerequationsPourCompte(...).
        final List<Perequation> perequations =
                List.of(new Perequation(0L, 0L, LocalDate.of(2020, 1, 1), new BigDecimal("0.00"),
                        "libelle", TypeTransaction.PEREQUATION, true));
        when(mockJfxMetierInterface.listerPerequationsPourCompte(0L, LocalDate.of(2020, 1, 1),
                LocalDate.of(2020, 1, 1), Optional.of(true))).thenReturn(perequations);

        // Run the test
        final List<PointProjectionMensuel> result =
                serviceProjectionUnderTest.projeterSoldesDebutMois(List.of(0L),
                        YearMonth.of(2020, Month.JANUARY), YearMonth.of(2020, Month.JANUARY));

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
        verify(mockCalculParMois).dernierPerequation(LocalDate.of(2020, 1, 1), 0L);
    }

    @Test
    void testProjeterSoldesDebutMois_JfxMetierInterfaceListerComptesReturnsNoItems() {
        // Setup
        when(mockJfxMetierInterface.listerComptes()).thenReturn(Collections.emptyList());

        // Run the test
        final List<PointProjectionMensuel> result =
                serviceProjectionUnderTest.projeterSoldesDebutMois(List.of(0L),
                        YearMonth.of(2020, Month.JANUARY), YearMonth.of(2020, Month.JANUARY));

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testProjeterSoldesDebutMois_moisFinBeforeMoisDebug() {
        // Setup
        // Run the test
        assertThatThrownBy(() ->
                serviceProjectionUnderTest.projeterSoldesDebutMois(List.of(0L),
                        YearMonth.of(2020, Month.FEBRUARY),
                        YearMonth.of(2020, Month.JANUARY))).isInstanceOf(
                IllegalArgumentException.class);
    }

    @Test
    void testProjeterSoldesDebutMois_ListeVide() {
        // Setup
        // Run the test
        assertThat(
                serviceProjectionUnderTest.projeterSoldesDebutMois(List.of(),
                        YearMonth.of(2020, Month.JANUARY),
                        YearMonth.of(2020, Month.JANUARY))).isEmpty();
    }

    @Test
    void testProjeterSoldesDebutMois_JfxMetierInterfaceListerPerequationsPourCompteReturnsNoItems() {
        // Setup
        final List<PointProjectionMensuel> expectedResult =
                List.of(new PointProjectionMensuel(0L, "nom", YearMonth.of(2020, Month.JANUARY),
                        LocalDate.of(2020, 1, 1), new BigDecimal("0.00")));

        // Configure JfxMetierInterface.listerComptes(...).
        final List<Compte> comptes =
                List.of(new Compte(0L, "nom", new BigDecimal("0.00"), LocalDate.of(2020, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>(Map.ofEntries(
                        Map.entry(LocalDate.of(2020, 1, 1),
                                new TauxInteret(0L, 0L, LocalDate.of(2020, 1, 1),
                                        new BigDecimal("0.00")))))));
        when(mockJfxMetierInterface.listerComptes()).thenReturn(comptes);

        when(mockJfxMetierInterface.listerPerequationsPourCompte(0L, LocalDate.of(2020, 1, 1),
                LocalDate.of(2020, 1, 1), Optional.of(true))).thenReturn(
                List.of(new Perequation(0, 0, LocalDate.of(2020, 1, 1),
                        new BigDecimal("0.00"), "libelle", TypeTransaction.PEREQUATION,
                        true)));

        // Run the test
        final List<PointProjectionMensuel> result =
                serviceProjectionUnderTest.projeterSoldesDebutMois(List.of(0L),
                        YearMonth.of(2020, Month.JANUARY), YearMonth.of(2020, Month.JANUARY));

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
        verify(mockCalculParMois).dernierPerequation(LocalDate.of(2020, 1, 1), 0L);
    }
}
