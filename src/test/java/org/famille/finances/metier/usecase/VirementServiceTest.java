package org.famille.finances.metier.usecase;

import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirementServiceTest {

    @Mock
    private JfxMetierInterface jfxMetierInterface;

    @Mock
    private CalculDeltaAjustement calculDeltaAjustement;

    private VirementService virementService;

    @BeforeEach
    void setUp() {
        virementService = new VirementService(jfxMetierInterface, calculDeltaAjustement);
    }

    @Test
    void creerVirement_creeDeuxOperationsSourceEtDestination() {
        final LocalDate d = LocalDate.of(2025, 1, 15);
        final UUID virementId = UUID.randomUUID();
        final OperationAffichage op = new OperationAffichage(
                0L, 1L, 4L, "Virement épargne", new BigDecimal("200.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, virementId);

        when(jfxMetierInterface.creerOperation(any(Operation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        final Operation cree = virementService.creerVirement(op, 2L);

        assertThat(cree).isNotNull();
        assertThat(cree.virement()).isEqualTo(virementId);
        verify(jfxMetierInterface, Mockito.times(2)).creerOperation(
                any(Operation.class));
    }

    @Test
    void supprimerVirementIsole_delegueAuProxy() {
        final LocalDate d = LocalDate.of(2025, 1, 15);
        final UUID uuid = UUID.randomUUID();
        final OperationAffichage op = new OperationAffichage(
                10L, 1L, 4L, "Virement", new BigDecimal("100.00"),
                TypeTransaction.DEPENSE, TypeFrequence.UNIQUE, d, 1, d, null, uuid);

        virementService.supprimerVirementIsole(op);

        verify(jfxMetierInterface).supprimerOperation(10L);
    }
}
