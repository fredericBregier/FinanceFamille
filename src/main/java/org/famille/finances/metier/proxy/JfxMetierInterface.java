package org.famille.finances.metier.proxy;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.backend.compte.CompteRepository;
import org.famille.finances.backend.nature.NatureRepository;
import org.famille.finances.backend.operation.OperationRepository;
import org.famille.finances.backend.perequation.PerequationRepository;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Nature;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
import org.jboss.logging.Logger;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.famille.finances.application.transverse.OutilsJfx.ID_EMPTY;

@ApplicationScoped
public class JfxMetierInterface {
    private static final Logger LOG = Logger.getLogger(JfxMetierInterface.class);
    private final CompteRepository compteRepository;
    private final NatureRepository natureRepository;
    private final PerequationRepository perequationRepository;
    private final OperationRepository operationRepository;

    public JfxMetierInterface(final CompteRepository compteRepository,
                              final NatureRepository natureRepository,
                              final PerequationRepository perequationRepository,
                              final OperationRepository operationRepository) {
        this.compteRepository = compteRepository;
        this.natureRepository = natureRepository;
        this.perequationRepository = perequationRepository;
        this.operationRepository = operationRepository;
    }

    public Optional<Compte> recupererCompte(final long id) {
        return compteRepository.recupererCompte(id);
    }

    public List<Nature> listerNatures() {
        return natureRepository.listNatures();
    }

    public List<Nature> listerAllNatures() {
        return natureRepository.listAllNatures();
    }

    public Nature creerNature(final String libelle) {
        return natureRepository.creerNature(libelle);
    }

    public void mettreAJourNature(final Nature nature) {
        natureRepository.updateNature(nature);
    }

    public void supprimerPerequationOuInteret(final long id) {
        LOG.debugf("supprimerPerequationOuInteret %d", id);
        perequationRepository.effacerPerequationOuInteret(id);
    }

    public Optional<Perequation> dernierPerequationAvantDate(final long idCompte,
                                                             final LocalDate dateLimite,
                                                             final Optional<Boolean> automaticOpt) {
        LOG.debugf("dernierPerequationAvantDate %d %s", idCompte, dateLimite);
        return perequationRepository.dernierPerequationAvantDate(idCompte, dateLimite,
                automaticOpt);
    }

    public Optional<Perequation> recupererPerequationADate(final long idCompte,
                                                           final LocalDate dateSelectionnee) {
        return perequationRepository.perequationADate(idCompte, dateSelectionnee);
    }

    public Optional<Perequation> interetADate(final long idCompte,
                                              final LocalDate dateSelectionnee) {
        return perequationRepository.interetADate(idCompte, dateSelectionnee);
    }


    public List<Operation> recupererOperationsPlage(final long idCompte,
                                                    final LocalDate dateDebut,
                                                    final LocalDate dateFinInclusive) {
        return operationRepository.recupererOperationsPlage(idCompte, dateDebut, dateFinInclusive);
    }

    public List<Perequation> listerPerequationsPlage(final long idCompte,
                                                     final LocalDate dateDebut,
                                                     final LocalDate dateFinInclusive) {
        return perequationRepository.listerPerequationsPlage(idCompte, dateDebut, dateFinInclusive);
    }

    public List<Perequation> listerInteretsPlage(final long idCompte,
                                                 final LocalDate dateDebut,
                                                 final LocalDate dateFinInclusive) {
        return perequationRepository.listerInteretsPlage(idCompte, dateDebut, dateFinInclusive);
    }

    public List<Operation> recupererOperationsADate(final long idCompte,
                                                    final LocalDate dateSelectionnee) {
        return operationRepository.recupererOperationsADate(idCompte, dateSelectionnee);
    }

    public void supprimerCompteEtDependances(final Compte accountToDelete) {
        supprimerPerequationsOuInterets(accountToDelete);
        supprimerOperations(accountToDelete);
        supprimerCompte(accountToDelete);
    }

    public void supprimerPerequationsOuInterets(final Compte compte) {
        LOG.debugf("supprimerPerequationsOuInterets %d", compte.id());
        perequationRepository.effacerPerequationsOuInterets(compte.id());
    }

    public void supprimerOperations(final Compte compte) {
        LOG.debugf("supprimerOperations %s", compte);
        operationRepository.removeOperations(compte.id());
    }

    public void supprimerCompte(final Compte compte) {
        LOG.debugf("supprimerCompte %d", compte);
        compteRepository.deleteCompte(compte);
    }

    public Compte mettreAJourCompte(final Compte select, final Compte result,
                                    final LocalDate datePlusAncienneModifTaux) {
        final Compte compte;
        if (select != null) {
            compte = result;
            mettreAJourCompte(compte);
        } else {
            compte = creerCompte(result);
        }

        if (datePlusAncienneModifTaux != null) {
            // Nettoyage des intérêts et péréquation à compter de cette date
            supprimerInteretsEtPerequationsDuLendemain(compte.id(), datePlusAncienneModifTaux);
        }
        return compte;
    }

    public void mettreAJourCompte(final Compte compte) {
        LOG.debugf("mettreAJourCompte %s", compte);
        compteRepository.updateCompte(compte);
    }

    public Compte creerCompte(final Compte compte) {
        LOG.debugf("creerComptes");
        return compteRepository.creerCompte(compte);
    }

    public void supprimerInteretsEtPerequationsDuLendemain(final long idCompte,
                                                           final LocalDate dateDebut) {
        LOG.debugf("supprimerInteretsEtPerequationsDuLendemain %d %s", idCompte, dateDebut);
        perequationRepository.effacerPerequationsOuInterets(idCompte, dateDebut.plusDays(1));
        perequationRepository.effacerInterets(idCompte, dateDebut);
    }

    public OperationAffichage mettteAJourOperationOuInsertion(
            final OperationAffichage operationToEdit, final OperationAffichage updatedOperation) {
        OperationAffichage finalOp = null;
        if (operationToEdit == null || updatedOperation.id() == ID_EMPTY) {
            finalOp = creerOperation(updatedOperation.transformeOperation()).transforme(
                    updatedOperation.date());
        } else {
            mettreAJourOperation(updatedOperation.transformeOperation());
        }
        supprimerPerequationsOuInterets(updatedOperation.idCompte(),
                updatedOperation.debut().plusDays(1));
        return finalOp;
    }

    public Operation creerOperation(final Operation operation) {
        LOG.debugf("creerOperation %s", operation);
        return operationRepository.creerOperation(operation);
    }

    public void mettreAJourOperation(final Operation operation) {
        LOG.debugf("mettreAJourOperation %s", operation);
        operationRepository.updateOperation(operation);
    }

    public void supprimerPerequationsOuInterets(final long idCompte, final LocalDate dateDebut) {
        LOG.debugf("supprimerPerequationsOuInterets %d %s", idCompte, dateDebut);
        perequationRepository.effacerPerequationsOuInterets(idCompte, dateDebut);
    }

    public List<Operation> recupereVirement(final UUID virement) {
        return operationRepository.recupereVirement(virement);
    }

    public OperationAffichage mettteAJourOuInsertionPerequation(
            final OperationAffichage operationToEdit, final Perequation updatedOperation) {
        OperationAffichage finalOp = null;
        if (operationToEdit == null || updatedOperation.id() == ID_EMPTY) {
            finalOp = creerPerequationOuInteret(updatedOperation).transformePerequation();
        } else {
            mettreAJourPerequationOuInteret(updatedOperation);
        }
        supprimerPerequationsOuInterets(updatedOperation.idCompte(),
                updatedOperation.date().plusDays(1));
        return finalOp;
    }

    public Perequation creerPerequationOuInteret(final Perequation perequation) {
        LOG.debugf("creerPerequationOuInteret %s", perequation);
        final Perequation perequation1 =
                perequationRepository.ajouterPerequationOuInteret(perequation);
        supprimerPerequationsOuInterets(perequation.idCompte(), perequation.date().plusDays(1));
        return perequation1;
    }

    public void mettreAJourPerequationOuInteret(final Perequation perequation) {
        LOG.debugf("mettreAJourPerequationOuInteret %s", perequation);
        perequationRepository.updatePerequationOuInteret(perequation);
        supprimerPerequationsOuInterets(perequation.idCompte(), perequation.date().plusDays(1));
    }

    public List<Perequation> listerPerequationsPourCompte(final long idCompte,
                                                          final LocalDate debutIntervalle,
                                                          final LocalDate finIntervalle,
                                                          final Optional<Boolean> automaticOpt) {
        return perequationRepository.listerPerequationsPourCompte(idCompte, debutIntervalle,
                finIntervalle, automaticOpt);
    }

    public List<Operation> listerOperationsPourNature(final long idNature, final LocalDate start,
                                                      final LocalDate end) {
        return operationRepository.listerOperationsPourNature(idNature, start, end);
    }

    public List<Operation> listerOperationsPourNature(final long idNature) {
        return operationRepository.listerOperationsPourNature(idNature);
    }

    public List<Perequation> listerPerequationsPourNature(final long idNature,
                                                          final LocalDate start,
                                                          final LocalDate end) {
        return perequationRepository.listerPerequationsPourNature(idNature, start, end);
    }

    public List<Perequation> listerPerequationsPourNature(final long idNature) {
        return perequationRepository.listerPerequationsPourNature(idNature);
    }

    public void supprimerOperationsRecurrentes(final OperationAffichage operationToDelete) {
        supprimerInteretsEtPerequationsDuLendemain(operationToDelete.idCompte(),
                operationToDelete.debut());
        supprimerOperation(operationToDelete.id());
    }

    public void supprimerOperation(final long id) {
        LOG.debugf("supprimerOperation %d", id);
        operationRepository.removeOperation(id);
    }

    public void supprimerNatureEtDependances(final Nature toDelete) {
        final Map<Long, LocalDate> datesMinParCompte = new HashMap<>();
        for (final Operation op : operationRepository.listerOperationsPourNature(toDelete.id())) {
            if (op == null || op.debut() == null) {
                continue;
            }
            datesMinParCompte.merge(op.idCompte(), op.debut(),
                    (a, b) -> a.isBefore(b) ? a : b);
        }
        supprimerOperations(toDelete);
        supprimerNature(toDelete);
        for (final Map.Entry<Long, LocalDate> entry : datesMinParCompte.entrySet()) {
            supprimerInteretsEtPerequationsDuLendemain(entry.getKey(),
                    entry.getValue().minusDays(1));
        }
    }

    public void supprimerOperations(final Nature nature) {
        LOG.debugf("supprimerOperations %s", nature);
        operationRepository.removeOperationsByNature(nature.id());
    }

    public void supprimerNature(final Nature nature) {
        LOG.debugf("supprimerNature");
        natureRepository.deleteNature(nature);
    }

    public void forcerNettoyagePerequationsAutomatiques() {
        for (final Compte compte : listerComptes()) {
            if (compte == null) {
                continue;
            }
            final LocalDate dateRef = compte.dateDebut() != null
                    ? compte.dateDebut().minusDays(1)
                    : LocalDate.MIN;
            supprimerInteretsEtPerequationsDuLendemain(compte.id(), dateRef);
        }
    }

    public List<Compte> listerComptes() {
        return compteRepository.listerComptes();
    }
}
