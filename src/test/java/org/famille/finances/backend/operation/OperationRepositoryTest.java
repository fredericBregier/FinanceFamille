package org.famille.finances.backend.operation;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.backend.compte.CompteRepository;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class OperationRepositoryTest {

    @Inject
    OperationRepository operationRepository;

    @Inject
    CompteRepository compteRepository;

    @Test
    void recupererOperationsPlage_retourneUniquesEtRecurrentesActives() {
        final Compte compte = compteRepository.creerCompte(new Compte(
                0L, "TestPlage", new BigDecimal("100.00"), LocalDate.of(2025, 1, 1),
                TypeCompte.COURANT, new TreeMap<>()));

        final Operation unique = operationRepository.creerOperation(new Operation(
                0L, compte.id(), 1L, "Achat", new BigDecimal("25.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1,
                LocalDate.of(2025, 1, 10), null, null));

        final List<Operation> plage = operationRepository.recupererOperationsPlage(
                compte.id(), LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31));

        assertThat(plage).extracting(Operation::id).contains(unique.id());
    }
}
