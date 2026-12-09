package org.famille.finances.backend;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.famille.finances.backend.nature.NatureRepository;

@ApplicationScoped
public class ReferentialSeeder {

    public static final long ID_SOLDE_OPERATION = 1;
    public static final long ID_PEREQUATION_OPERATION = 2;
    public static final long ID_INTERETS_OPERATION = 3;
    public static final long ID_VIREMENT_OPERATION = 4;
    public static final String INSERT_INTO = "insert into natureentity (id, libelle) values (";
    private final NatureRepository natureRepository;
    private final EntityManager em;

    public ReferentialSeeder(final NatureRepository natureRepository, final EntityManager em) {
        this.natureRepository = natureRepository;
        this.em = em;
    }


    @Transactional
    public void seed(@Observes final StartupEvent event) {
        if (natureRepository.findById(1L) == null) {

            em.createNativeQuery(INSERT_INTO + ID_SOLDE_OPERATION + ", 'SOLDE DE DEBUT DE MOIS')")
                    .asStatement().execute();
            em.createNativeQuery(INSERT_INTO + ID_PEREQUATION_OPERATION + ", 'PEREQUATION')")
                    .asStatement().execute();
            em.createNativeQuery(INSERT_INTO + ID_INTERETS_OPERATION + ", 'INTERETS')")
                    .asStatement().execute();
            em.createNativeQuery(INSERT_INTO + ID_VIREMENT_OPERATION + ", 'VIREMENT')")
                    .asStatement().execute();

            em.createNativeQuery(
                            "ALTER SEQUENCE natureentity_seq RESTART WITH " + (ID_VIREMENT_OPERATION + 1))
                    .asStatement().execute();
        }
    }
}
