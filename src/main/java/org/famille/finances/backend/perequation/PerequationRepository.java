package org.famille.finances.backend.perequation;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeTransaction;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PerequationRepository implements PanacheRepository<PerequationEntity> {

    @Transactional
    public void effacerPerequationsOuInterets(final long idCompte, final LocalDate debut) {
        delete("date >= ?1 and idCompte = ?2 and isAutomatique = true", debut, idCompte);
    }

    @Transactional
    public void effacerInterets(final long idCompte, final LocalDate debut) {
        delete("date >= ?1 AND idCompte = ?2 and type = ?3 and isAutomatique = true", debut,
                idCompte, TypeTransaction.INTERET);
    }

    @Transactional
    public void effacerPerequationsOuInterets(final long idCompte) {
        delete("idCompte", idCompte);
    }

    @Transactional
    public void effacerPerequationOuInteret(final long id) {
        deleteById(id);
    }

    @Transactional
    public void updatePerequationOuInteret(final Perequation perequation) {
        final PerequationEntity perequationEntity = findByIdOptional(perequation.id()).orElseThrow()
                .setIdCompte(perequation.idCompte()).setDate(perequation.date())
                .setMontantReel(perequation.montantReel()).setLibelle(perequation.libelle())
                .setType(perequation.type()).setAutomatique(perequation.isAutomatique());
        persist(perequationEntity);
    }

    @Transactional
    public Perequation ajouterPerequationOuInteret(final Perequation perequation) {
        final PerequationEntity perequationEntity = new PerequationEntity();
        perequationEntity.setIdCompte(perequation.idCompte()).setDate(perequation.date())
                .setMontantReel(perequation.montantReel()).setLibelle(perequation.libelle())
                .setAutomatique(perequation.isAutomatique()).setType(perequation.type());
        persist(perequationEntity);
        return new Perequation(perequationEntity.getId(), perequationEntity.getIdCompte(),
                perequationEntity.getDate(), perequationEntity.getMontantReel(),
                perequationEntity.getLibelle(), perequationEntity.getType(),
                perequationEntity.isAutomatique());
    }

    @Transactional
    public Optional<Perequation> dernierPerequationAvantDate(final long idCompte,
                                                             final LocalDate dateLimite,
                                                             final Optional<Boolean> automaticOpt) {
        final Optional<PerequationEntity> optionalPerequationEntity = automaticOpt.isEmpty() ?
                find("idCompte = ?1 AND date <= ?2 AND type = ?3", Sort.descending("date"),
                        idCompte, dateLimite, TypeTransaction.PEREQUATION).firstResultOptional() :
                find("idCompte = ?1 AND date <= ?2 AND type = ?3 AND isAutomatique = ?4",
                        Sort.descending("date"), idCompte, dateLimite, TypeTransaction.PEREQUATION,
                        automaticOpt.get()).firstResultOptional();
        if (optionalPerequationEntity.isPresent()) {
            final PerequationEntity perequationEntity = optionalPerequationEntity.get();
            return Optional.of(
                    new Perequation(perequationEntity.getId(), perequationEntity.getIdCompte(),
                            perequationEntity.getDate(), perequationEntity.getMontantReel(),
                            perequationEntity.getLibelle(), perequationEntity.getType(),
                            perequationEntity.isAutomatique()));
        } else {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<Perequation> perequationADate(final long idCompte,
                                                  final LocalDate dateCourante) {
        final Optional<PerequationEntity> optionalPerequationEntity =
                find("idCompte = ?1 AND date = ?2 AND type = ?3", Sort.descending("date"), idCompte,
                        dateCourante, TypeTransaction.PEREQUATION).firstResultOptional();
        if (optionalPerequationEntity.isPresent()) {
            final PerequationEntity perequationEntity = optionalPerequationEntity.get();
            return Optional.of(
                    new Perequation(perequationEntity.getId(), perequationEntity.getIdCompte(),
                            perequationEntity.getDate(), perequationEntity.getMontantReel(),
                            perequationEntity.getLibelle(), perequationEntity.getType(),
                            perequationEntity.isAutomatique()));
        } else {
            return Optional.empty();
        }
    }

    @Transactional
    public Optional<Perequation> interetADate(final long idCompte, final LocalDate dateCourante) {
        final Optional<PerequationEntity> optionalPerequationEntity =
                find("idCompte = ?1 AND date = ?2 AND type = ?3", Sort.descending("date"), idCompte,
                        dateCourante, TypeTransaction.INTERET).firstResultOptional();
        if (optionalPerequationEntity.isPresent()) {
            final PerequationEntity perequationEntity = optionalPerequationEntity.get();
            return Optional.of(
                    new Perequation(perequationEntity.getId(), perequationEntity.getIdCompte(),
                            perequationEntity.getDate(), perequationEntity.getMontantReel(),
                            perequationEntity.getLibelle(), perequationEntity.getType(),
                            perequationEntity.isAutomatique()));
        } else {
            return Optional.empty();
        }
    }

    @Transactional
    public List<Perequation> listerPerequationsPourNature(final long idNature,
                                                          final LocalDate debutIntervalle,
                                                          final LocalDate finIntervalle) {
        /*
         * operation: idNature == nature
         * - UNIQUE : debutIntervalle <= date <= finIntervalle
         */
        final List<PerequationEntity> liste = list("""
                        type = ?1 AND date >= ?2 AND date <= ?3 AND isAutomatique = ?4
                        """, Sort.ascending("date"),
                idNature == ConfigurationFinancesService.ID_INTERETS_OPERATION ?
                        TypeTransaction.INTERET :
                        TypeTransaction.PEREQUATION, debutIntervalle, finIntervalle, false);
        return liste.stream().map(p -> new Perequation(p.getId(), p.getIdCompte(), p.getDate(),
                p.getMontantReel(), p.getLibelle(), p.getType(), p.isAutomatique())).toList();
    }

    @Transactional
    public List<Perequation> listerPerequationsPourNature(final long idNature) {
        /*
         * operation: idNature == nature
         * - UNIQUE
         */
        final List<PerequationEntity> liste = list("""
                        type = ?1 AND isAutomatique = ?2
                        """, Sort.ascending("date"),
                idNature == ConfigurationFinancesService.ID_INTERETS_OPERATION ?
                        TypeTransaction.INTERET :
                        TypeTransaction.PEREQUATION, false);
        return liste.stream().map(p -> new Perequation(p.getId(), p.getIdCompte(), p.getDate(),
                p.getMontantReel(), p.getLibelle(), p.getType(), p.isAutomatique())).toList();
    }


    @Transactional
    public List<Perequation> listerPerequationsPlage(final long idCompte,
                                                     final LocalDate dateDebut,
                                                     final LocalDate dateFinInclusive) {
        final List<PerequationEntity> liste = list("""
                        idCompte = ?1 AND type = ?2 AND date >= ?3 AND date <= ?4
                        """, Sort.ascending("date"),
                idCompte, TypeTransaction.PEREQUATION, dateDebut, dateFinInclusive);
        return liste.stream().map(p -> new Perequation(p.getId(), p.getIdCompte(), p.getDate(),
                p.getMontantReel(), p.getLibelle(), p.getType(), p.isAutomatique())).toList();
    }

    @Transactional
    public List<Perequation> listerInteretsPlage(final long idCompte,
                                                 final LocalDate dateDebut,
                                                 final LocalDate dateFinInclusive) {
        final List<PerequationEntity> liste = list("""
                        idCompte = ?1 AND type = ?2 AND date >= ?3 AND date <= ?4
                        """, Sort.ascending("date"),
                idCompte, TypeTransaction.INTERET, dateDebut, dateFinInclusive);
        return liste.stream().map(p -> new Perequation(p.getId(), p.getIdCompte(), p.getDate(),
                p.getMontantReel(), p.getLibelle(), p.getType(), p.isAutomatique())).toList();
    }

    @Transactional
    public List<Perequation> listerPerequationsPourCompte(final long idCompte,
                                                          final LocalDate debutIntervalle,
                                                          final LocalDate finIntervalle,
                                                          final Optional<Boolean> automaticOpt) {
        /*
         * operation: idNature == nature
         * - UNIQUE : debutIntervalle <= date <= finIntervalle
         */
        final List<PerequationEntity> liste = automaticOpt.isEmpty() ? list("""
                        type = ?1 AND date >= ?2 AND date <= ?3 AND idCompte = ?4
                        """, Sort.ascending("date"), TypeTransaction.PEREQUATION, debutIntervalle,
                finIntervalle, idCompte) : list("""
                        type = ?1 AND date >= ?2 AND date <= ?3 AND idCompte = ?4 AND isAutomatique = ?5
                        """, Sort.ascending("date"), TypeTransaction.PEREQUATION, debutIntervalle,
                finIntervalle, idCompte, automaticOpt.get());
        return liste.stream().map(p -> new Perequation(p.getId(), p.getIdCompte(), p.getDate(),
                p.getMontantReel(), p.getLibelle(), p.getType(), p.isAutomatique())).toList();
    }
}
