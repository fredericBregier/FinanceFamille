package org.famille.finances.backend;

import io.quarkus.runtime.StartupEvent;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Statement;
import jakarta.persistence.StatementOrTypedQuery;
import org.famille.finances.backend.nature.NatureEntity;
import org.famille.finances.backend.nature.NatureRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferentialSeederMockTest {

    @Mock
    private NatureRepository natureRepository;
    @Mock
    private EntityManager em;
    @Mock
    private StatementOrTypedQuery query;
    @Mock
    private Statement statement;

    @Test
    void seed_quandDejaPresent_neFaitRien() {
        when(natureRepository.findById(1L)).thenReturn(new NatureEntity());
        new ReferentialSeeder(natureRepository, em).seed(new StartupEvent());
        verify(em, never()).createNativeQuery(anyString());
    }

    @Test
    void seed_quandAbsent_insereReferentielEtResetSequence() {
        when(natureRepository.findById(1L)).thenReturn(null);
        when(query.asStatement()).thenReturn(statement);
        when(em.createNativeQuery(anyString())).thenReturn(query);

        new ReferentialSeeder(natureRepository, em).seed(new StartupEvent());
        verify(em, times(5)).createNativeQuery(anyString());
    }
}