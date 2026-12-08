package org.famille.finances.backend.compte;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.TauxInteret;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

@ApplicationScoped
public class CompteRepository implements PanacheRepository<CompteEntity> {
    private final TauxRepository tauxRepository;

    public CompteRepository(final TauxRepository tauxRepository) {
        this.tauxRepository = tauxRepository;
    }

    @Transactional
    public Optional<Compte> recupererCompte(final long id) {
        final Optional<CompteEntity> compteEntity = findByIdOptional(id);
        if (compteEntity.isEmpty()) {
            return Optional.empty();
        }
        final CompteEntity ce = compteEntity.get();
        return Optional.of(new Compte(ce.id, ce.nom, ce.balanceInitial, ce.dateDebut, ce.type,
                tauxRepository.tauxInterets(ce.id)));
    }

    @Transactional
    public List<Compte> listerComptes() {
        return listAll(Sort.ascending("id")).stream()
                .map(ce -> new Compte(ce.id, ce.nom, ce.balanceInitial, ce.dateDebut, ce.type,
                        tauxRepository.tauxInterets(ce.id))).toList();
    }

    @Transactional
    public void deleteCompte(final Compte compte) {
        tauxRepository.deleteTauxInterets(compte.id());
        deleteById(compte.id());
    }

    @Transactional
    public void updateCompte(final Compte compte) {
        final CompteEntity compteEntity =
                findByIdOptional(compte.id()).orElseThrow().setNom(compte.nom())
                        .setBalanceInitial(compte.balance_initial())
                        .setDateDebut(compte.dateDebut())
                        .setType(compte.type());
        tauxRepository.deleteTauxInterets(compte.id());
        persist(compteEntity);
        for (final TauxInteret taux : compte.taux_interets().values()) {
            tauxRepository.creerTauxInterets(compte.id(), taux.dateTaux(), taux.taux());
        }
    }

    @Transactional
    public Compte creerCompte(final Compte compte) {
        final CompteEntity compteEntity = new CompteEntity();
        compteEntity.setNom(compte.nom()).setBalanceInitial(compte.balance_initial())
                .setDateDebut(compte.dateDebut()).setType(compte.type());
        persist(compteEntity);
        tauxRepository.deleteTauxInterets(compteEntity.getId());
        final TreeMap<LocalDate, TauxInteret> tauxTree = new TreeMap<>();
        for (final TauxInteret taux : compte.taux_interets().values()) {
            final TauxInteret tauxInteret = tauxRepository.creerTauxInterets(compteEntity.getId(),
                    taux.dateTaux(),
                    taux.taux());
            tauxTree.put(taux.dateTaux(), new TauxInteret(tauxInteret.id(),
                    tauxInteret.idCompte(), tauxInteret.dateTaux(), tauxInteret.taux()));
        }

        return new Compte(compteEntity.getId(), compteEntity.getNom(),
                compteEntity.getBalanceInitial(), compteEntity.getDateDebut(),
                compteEntity.getType(), tauxTree);
    }
}
