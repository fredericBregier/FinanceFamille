package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.OperationAffichage;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.outils.GestionEuros;
import org.famille.finances.metier.proxy.JfxMetierInterface;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.famille.finances.application.transverse.OutilsJfx.ID_EMPTY;

@ApplicationScoped
public class CalculParMois {
    public static final int PEREQUATION_SOLDE_AVANT_DATE = -10;
    public static final String AUTOMATIQUE = "automatique";
    public static final String SOLDE_DE_DEBUT_DE_MOIS = "Solde de début de mois";
    public static final String PEREQUATION_FICTIF = "Péréquation fictive";
    public static final String INTERETS = "Intérêts de la quinzaine";
    private static final Logger LOG = Logger.getLogger(CalculParMois.class);
    private final Interet interet;
    private final JfxMetierInterface jfxMetierInterface;

    public CalculParMois(final Interet interet, final JfxMetierInterface jfxMetierInterface) {
        this.interet = interet;
        this.jfxMetierInterface = jfxMetierInterface;
    }

    public Perequation dernierPerequation(final LocalDate dateLimite, final long idCompte) {
        LOG.debugf("dernierPerequation %s %d", dateLimite, idCompte);
        final Compte compte = getCompte(idCompte);
        final LocalDate dateDebut = dateLimite.withDayOfMonth(1);
        // récupération du dernier Perequation avant cette date
        final Optional<Perequation> dernierExistant =
                jfxMetierInterface.dernierPerequationAvantDate(idCompte, dateDebut,
                        Optional.empty());
        final Perequation dernierPerequation;
        if (dernierExistant.isPresent()) {
            dernierPerequation =
                    creerPerequationsRetourneLeDernier(compte, dateDebut, dernierExistant.get());
        } else {
            final Perequation fakePerequation =
                    new Perequation(ID_EMPTY, compte.id(), compte.dateDebut(),
                            compte.balanceInitial(), PEREQUATION_FICTIF,
                            TypeTransaction.PEREQUATION, true);
            dernierPerequation =
                    creerPerequationsRetourneLeDernier(compte, dateDebut, fakePerequation);
        }
        // retourne le dernier Perequation dans le mois précédent la date
        LOG.debugf("dernierPerequation FIN %s %d %s\n\n", dateLimite, idCompte, dernierPerequation);
        return dernierPerequation;
    }

    Compte getCompte(final long idCompte) {
        final Optional<Compte> compteOpt = jfxMetierInterface.recupererCompte(idCompte);
        if (compteOpt.isEmpty()) {
            throw new IllegalArgumentException("Compte n'existe pas: " + idCompte);
        }
        return compteOpt.get();
    }

    // la date est en début d'un mois (1er) et dernier Perequation avant ou égal à ce jour (donc
    // mois avant ou même jour)
    Perequation creerPerequationsRetourneLeDernier(final Compte compte, final LocalDate dateLimite,
                                                   final Perequation dernier) {
        Perequation dernierPerequation = dernier;
        LocalDate dateDebut = dernier.date();
        // => Perequation est trop ancien => il faut créer les Perequations
        // intermédiaires ainsi que les intérêts
        if (dateDebut.isBefore(dateLimite)) {
            // Suppression des Perequations et Interets à compter de cette date
            jfxMetierInterface.supprimerInteretsEtPerequationsDuLendemain(compte.id(), dateDebut);
        }
        while (dateDebut.isBefore(dateLimite)) {
            final LocalDate dateMoisPerequation = dateDebut.plusMonths(1).withDayOfMonth(1);
            final BigDecimal solde =
                    calculSoldeAvantDate(compte, dateMoisPerequation, dernierPerequation);
            dernierPerequation = jfxMetierInterface.creerPerequationOuInteret(
                    new Perequation(ID_EMPTY, compte.id(), dateMoisPerequation, solde, AUTOMATIQUE,
                            TypeTransaction.PEREQUATION, true));
            dateDebut = dateMoisPerequation;
        }
        // le dernier Perequation
        return dernierPerequation;
    }

    BigDecimal calculSoldeAvantDate(final Compte compte, final LocalDate dateLimite,
                                    final Perequation perequation) {
        LOG.debugf("calculSoldeAvantDate %s %s %s", compte, dateLimite, perequation);
        // récupération de l'ensemble des opérations valides entre cet perequation et avant cette
        // date
        final LocalDate perequationDate = perequation.date();
        BigDecimal balanceCompte = perequation.montantReel();
        balanceCompte =
                genererListeOperationsMois(compte, perequationDate, dateLimite, balanceCompte,
                        null);
        return GestionEuros.arrondirEuros(balanceCompte);
    }

    BigDecimal genererListeOperationsMois(final Compte compte, final LocalDate dateDebut,
                                          final LocalDate fin, final BigDecimal balanceCompte,
                                          final List<OperationAffichage> operationAffichages) {
        LocalDate curseur = dateDebut;
        BigDecimal balanceEnCours = balanceCompte;
        while (curseur.isBefore(fin)) {
            balanceEnCours = operationsParJourParCompte(compte, curseur, balanceEnCours,
                    operationAffichages);
            // Jour suivant
            curseur = curseur.plusDays(1);
        }
        LOG.debugf("FIN genererListeOperationsMois %s %s %f %s", compte, curseur, balanceEnCours,
                operationAffichages);
        return balanceEnCours;
    }

    BigDecimal operationsParJourParCompte(final Compte compte, final LocalDate curseur,
                                          final BigDecimal balanceCompte,
                                          final List<OperationAffichage> operationAffichages) {
        // Recupérer l'ensemble des opérations pour la date curseur
        final List<Operation> operationsJour =
                jfxMetierInterface.recupererOperationsADate(compte.id(), curseur);
        final Optional<Perequation> perequationJour =
                jfxMetierInterface.recupererPerequationADate(compte.id(), curseur);
        BigDecimal balance = balanceCompte;
        if (perequationJour.isPresent() && !perequationJour.get().isAutomatique()) {
            // Si Perequation manuel : en premier avant les autres
            balance = transformePerequationEnOperation(operationAffichages, perequationJour.get());
        }
        if (!operationsJour.isEmpty()) {
            // Trier par Type et id
            final List<Operation> sortedOperations = operationsJour.stream()
                    .sorted(Comparator.comparing(Operation::typeTransaction)
                            .thenComparing(Operation::id)).toList();
            // Appliquer les opérations/ compte et calculer le nouveau solde du jour et
            // enregistrer la liste des opérations concernées / compte
            balance =
                    appliquerLesOperations(curseur, operationAffichages, sortedOperations, balance);
        }
        if (!compte.tauxInterets().isEmpty() && !curseur.isBefore(compte.dateDebut())) {
            // Calcul des intérêts (livrets et emprunts)
            balance = calculDesInterets(compte, curseur, operationAffichages, balance);
        }
        return balance;
    }

    BigDecimal transformePerequationEnOperation(final List<OperationAffichage> operationAffichages,
                                                final Perequation perequationJourExistant) {
        final BigDecimal balance = perequationJourExistant.montantReel();
        if (operationAffichages != null) {
            operationAffichages.add(perequationJourExistant.transformePerequation());
        }
        return balance;
    }

    BigDecimal appliquerLesOperations(final LocalDate curseur,
                                      final List<OperationAffichage> operationAffichages,
                                      final List<Operation> sortedOperations,
                                      final BigDecimal balance) {
        BigDecimal balanceCourante = balance;
        for (final Operation operation : sortedOperations) {
            if (operation.typeTransaction().equals(TypeTransaction.PEREQUATION)) {
                balanceCourante = operation.montant();
            } else if (operation.typeTransaction().equals(TypeTransaction.DEPENSE)) {
                balanceCourante = balanceCourante.subtract(operation.montant());
            } else {
                balanceCourante = balanceCourante.add(operation.montant());
            }
            if (operationAffichages != null) {
                operationAffichages.add(operation.transforme(curseur));
            }
        }
        return GestionEuros.arrondirEuros(balanceCourante);
    }

    BigDecimal calculDesInterets(final Compte compte, final LocalDate curseur,
                                 final List<OperationAffichage> operationAffichages,
                                 final BigDecimal balance) {
        BigDecimal balanceCourante = balance;
        if (curseur.getDayOfMonth() == Interet.PREMIERE_QUINZAINE ||
                curseur.getDayOfMonth() == Interet.DEUXIEME_QUINZAINE) {
            final Optional<Perequation> interetExistantOpt =
                    jfxMetierInterface.interetADate(compte.id(), curseur);
            final BigDecimal interets = appliquerInterets(compte, balanceCourante, curseur);
            final boolean isValideInteret = interets.compareTo(BigDecimal.ZERO) != 0;
            final Perequation interetNouveau =
                    gereNouveauOuUpdateInterets(compte, curseur, interetExistantOpt.orElse(null),
                            interets, isValideInteret);
            if (isValideInteret && interetNouveau != null) {
                balanceCourante = balanceCourante.add(interets);
                if (operationAffichages != null) {
                    operationAffichages.add(interetNouveau.transformeInteret());
                }
            }
            LOG.debugf("FIN calculDesInterets %s %s %f %d %f", compte, curseur, balance,
                    operationAffichages != null ? operationAffichages.size() : -1, interets);
        }
        return GestionEuros.arrondirEuros(balanceCourante);
    }

    BigDecimal appliquerInterets(final Compte compte, final BigDecimal balanceCourante,
                                 final LocalDate curseur) {
        if (compte.type() == TypeCompte.EMPRUNT && balanceCourante != null &&
                balanceCourante.compareTo(BigDecimal.ZERO) >= 0) {
            return BigDecimal.ZERO.setScale(GestionEuros.SCALE_EUROS, GestionEuros.ROUNDING);
        }
        return interet.calculInteretQuinzaine(compte, balanceCourante, curseur);
    }

    private Perequation gereNouveauOuUpdateInterets(final Compte compte, final LocalDate curseur,
                                                    final Perequation interetExistant,
                                                    final BigDecimal interets,
                                                    final boolean isValideInteret) {
        Perequation interetNouveau = null;
        if (interetExistant != null && interetExistant.montantReel().compareTo(interets) != 0) {
            if (!isValideInteret) {
                LOG.debugf("Interets invalide et différent %f %f", interetExistant.montantReel(),
                        interets);
                jfxMetierInterface.supprimerInteretsEtPerequationsDuLendemain(compte.id(), curseur);
            } else {
                LOG.debugf("Interets valide mais différent: %f %f", interetExistant.montantReel(),
                        interets);
                interetNouveau = new Perequation(interetExistant.id(), interetExistant.idCompte(),
                        interetExistant.date(), interets, interetExistant.libelle(),
                        interetExistant.type(), interetExistant.isAutomatique());
                jfxMetierInterface.mettreAJourPerequationOuInteret(interetNouveau);
            }
        } else if (interetExistant == null && isValideInteret) {
            LOG.debugf("Interets valide mais nouveau: %f", interets);
            interetNouveau = jfxMetierInterface.creerPerequationOuInteret(
                    new Perequation(ID_EMPTY, compte.id(), curseur, interets, INTERETS,
                            TypeTransaction.INTERET, true));
        } else {
            interetNouveau = interetExistant;
        }
        return interetNouveau;
    }

    public List<OperationAffichage> genererListeOperationsMois(final long idCompte,
                                                               final LocalDate jourDuMois,
                                                               final Perequation perequationAvant) {
        LOG.debugf("genererListeOperationsMois %d %s %s", idCompte, jourDuMois, perequationAvant);
        final Compte compte = getCompte(idCompte);
        final List<OperationAffichage> operationsMois = new ArrayList<>();
        final BigDecimal balanceCompte = perequationAvant.montantReel();
        final LocalDate jourSolde = perequationAvant.date();
        final OperationAffichage soldeDebutMois =
                new OperationAffichage(PEREQUATION_SOLDE_AVANT_DATE, idCompte,
                        ConfigurationFinancesService.ID_SOLDE_OPERATION, SOLDE_DE_DEBUT_DE_MOIS,
                        balanceCompte, TypeTransaction.PEREQUATION, jourSolde, true);
        operationsMois.add(soldeDebutMois);
        final LocalDate curseur = perequationAvant.date();
        final LocalDate finMois = jourDuMois.withDayOfMonth(1).plusMonths(1);
        genererListeOperationsMois(compte, curseur, finMois, balanceCompte, operationsMois);
        LOG.debugf("genererListeOperationsMois FIN %d %s %s %d\n\n", idCompte, jourDuMois,
                perequationAvant, operationsMois.size());
        return operationsMois;
    }

    public List<OperationAffichage> genererListeOperationsPourNature(final long idNature,
                                                                     final LocalDate start,
                                                                     final LocalDate end) {
        if (idNature <= ConfigurationFinancesService.ID_INTERETS_OPERATION) {
            // Dans Perequation
            final List<Perequation> liste =
                    jfxMetierInterface.listerPerequationsPourNature(idNature, start, end);
            LOG.debugf("Liste Perequations: %s", liste);
            if (idNature == ConfigurationFinancesService.ID_INTERETS_OPERATION) {
                return liste.stream().map(Perequation::transformeInteret).toList();
            }
            return liste.stream().map(Perequation::transformePerequation).toList();
        }

        return jfxMetierInterface.listerOperationsPourNature(idNature, start, end).stream()
                .flatMap(op -> op.transformerPourIntervalle(start, end).stream()).toList();
    }

    public List<OperationAffichage> genererListeOperationsPourNature(final long idNature) {
        if (idNature <= ConfigurationFinancesService.ID_INTERETS_OPERATION) {
            // Dans Perequation
            final List<Perequation> liste =
                    jfxMetierInterface.listerPerequationsPourNature(idNature);
            LOG.debugf("Liste Perequations: %s", liste);
            if (idNature == ConfigurationFinancesService.ID_INTERETS_OPERATION) {
                return liste.stream().map(Perequation::transformeInteret).toList();
            }
            return liste.stream().map(Perequation::transformePerequation).toList();
        }

        return jfxMetierInterface.listerOperationsPourNature(idNature).stream()
                .map(op -> op.transforme(LocalDate.now(Clock.systemDefaultZone()))).toList();
    }

}
