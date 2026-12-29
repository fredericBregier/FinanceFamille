package org.famille.finances.metier.usecase;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class GestionCacheTest {

    @Mock
    private CalculDeltaAjustement calculDeltaAjustement;
    @Mock
    private StatistiquesDepensesNatureService statistiquesDepensesNatureService;

    @Test
    void viderCache_videLesDeuxCaches() {
        new GestionCache(calculDeltaAjustement, statistiquesDepensesNatureService).viderCache();
        verify(calculDeltaAjustement).viderCache();
        verify(statistiquesDepensesNatureService).viderCache();
    }
}