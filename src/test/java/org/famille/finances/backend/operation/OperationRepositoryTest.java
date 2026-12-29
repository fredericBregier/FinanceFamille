package org.famille.finances.backend.operation;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.famille.finances.backend.compte.CompteRepository;
import org.famille.finances.backend.nature.NatureRepository;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class OperationRepositoryTest {

    @Inject
    OperationRepository operationRepository;

    @Inject
    CompteRepository compteRepository;
    @Inject
    NatureRepository natureRepository;

    @Test
    void recupererOperationsPlage_retourneUniquesEtRecurrentesActives() {
        final Compte compte = compteRepository.creerCompte(
                new Compte(0L, "TestPlage", new BigDecimal("100.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>()));

        final Operation unique = operationRepository.creerOperation(
                new Operation(0L, compte.id(), 1L, "Achat", new BigDecimal("25.00"),
                        TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, 1, LocalDate.of(2025, 1, 10),
                        null, null));

        final List<Operation> plage =
                operationRepository.recupererOperationsPlage(compte.id(), LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 31));

        assertThat(plage).extracting(Operation::id).contains(unique.id());
    }

    @Test
    void requetesDatesNatureVirementEtSuppressions() {
        final Nature nature = natureRepository.creerNature("NatureTestOps");
        final long idNature = nature.id();
        final Compte compte = compteRepository.creerCompte(
                new Compte(0L, "TestOps", new BigDecimal("100.00"), LocalDate.of(2025, 1, 1),
                        TypeCompte.COURANT, new TreeMap<>()));
        final UUID virementId = UUID.randomUUID();

        final Operation mensuelle = operationRepository.creerOperation(
                new Operation(0L, compte.id(), idNature, "Loyer", new BigDecimal("700.00"),
                        TypeTransaction.DEPENSE, TypeFrequence.MENSUEL, 1, LocalDate.of(2025, 1, 5),
                        null, virementId));
        final Operation unique = operationRepository.creerOperation(
                new Operation(0L, compte.id(), idNature, "Prime", new BigDecimal("200.00"),
                        TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, LocalDate.of(2025, 1, 15),
                        null, null));

        assertThat(operationRepository.recupererOperationsADate(compte.id(),
                LocalDate.of(2025, 2, 5))).extracting(Operation::id).contains(mensuelle.id())
                .doesNotContain(unique.id());

        assertThat(
                operationRepository.listerOperationsPourNature(idNature, LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 3, 1))).extracting(Operation::id)
                .contains(mensuelle.id(), unique.id());
        assertThat(operationRepository.listerOperationsPourNature(idNature)).extracting(
                        Operation::id)
                .contains(mensuelle.id(), unique.id());

        assertThat(operationRepository.recupereVirement(virementId)).extracting(Operation::id)
                .containsExactly(mensuelle.id());

        operationRepository.updateOperation(
                new Operation(unique.id(), compte.id(), idNature, "Prime maj",
                        new BigDecimal("250.00"),
                        TypeTransaction.RECETTE, TypeFrequence.UNIQUE, 1, LocalDate.of(2025, 1, 15),
                        null, null));
        assertThat(operationRepository.recupererOperationsADate(compte.id(),
                LocalDate.of(2025, 1, 15))).anySatisfy(
                o -> assertThat(o.label()).isEqualTo("Prime maj"));

        operationRepository.removeOperation(unique.id());
        assertThat(operationRepository.recupererOperationsADate(compte.id(),
                LocalDate.of(2025, 1, 15))).noneMatch(o -> o.id() == unique.id());

        operationRepository.removeOperationsByNature(idNature);
        assertThat(operationRepository.listerOperationsPourNature(idNature)).isEmpty();

        operationRepository.creerOperation(mensuelle);
        operationRepository.removeOperations(compte.id());
        assertThat(
                operationRepository.recupererOperationsPlage(compte.id(), LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 12, 31))).isEmpty();
    }
}
