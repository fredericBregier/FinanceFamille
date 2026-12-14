package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.ResultatDeltaAnnuel;
import org.famille.finances.metier.dto.ResumeAnnuelCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.outils.GestionEuros;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class CalculDeltaAjustement {
    private final Map<Long, ResumeAnnuelCompte> resultatDeltaAnnuelMap = new HashMap<>();
    private final JfxMetierInterface jfxMetierInterface;
    private final Interet interet;

    public CalculDeltaAjustement(final JfxMetierInterface jfxMetierInterface,
                                 final Interet interet) {
        this.jfxMetierInterface = jfxMetierInterface;
        this.interet = interet;
    }

    public void invalideDeltaCompte(final long compteId, final LocalDate dateDeModification) {
        final ResumeAnnuelCompte resultatDeltaAnnuel = resultatDeltaAnnuelMap.get(compteId);
        if (resultatDeltaAnnuel != null && resultatDeltaAnnuel.dateReference()
                .isAfter(dateDeModification.minusDays(1))) {
            resultatDeltaAnnuelMap.remove(compteId);
        }
    }

    public ResumeAnnuelCompte calculerResumeAnnuelCompte(final long compteId,
                                                         final LocalDate dateReference) {
        if (resultatDeltaAnnuelMap.containsKey(compteId)) {
            return resultatDeltaAnnuelMap.get(compteId);
        }
        final int annee = dateReference.getYear();
        final LocalDate debutAnnee = LocalDate.of(annee, Month.JANUARY, 1);
        final LocalDate finAnnee = LocalDate.of(annee, Month.DECEMBER, 31);

        final Compte compte = jfxMetierInterface.recupererCompte(compteId).orElseThrow();
        final Optional<Perequation> derniereManuelleOpt =
                jfxMetierInterface.dernierPerequationAvantDate(compteId, finAnnee,
                        Optional.of(Boolean.FALSE));

        final LocalDate dateLimite = derniereManuelleOpt.map(Perequation::date).orElse(null);
        final LocalDate dateResultat = dateLimite != null ? dateLimite : finAnnee;

        BigDecimal soldeSansPerequation = determinerSoldeDepartDebutAnnee(compte, debutAnnee);
        BigDecimal recettes = BigDecimal.ZERO;
        BigDecimal depenses = BigDecimal.ZERO;

        LocalDate curseur = debutAnnee;
        while (!curseur.isAfter(finAnnee)) {
            final boolean avantDateLimite = dateLimite != null && curseur.isBefore(dateLimite);

            final List<Operation> operationsJour =
                    jfxMetierInterface.recupererOperationsADate(compteId, curseur);

            BigDecimal mouvementSoldeJour = BigDecimal.ZERO;
            if (!operationsJour.isEmpty()) {
                for (final Operation operation : operationsJour) {
                    if (operation.montant() == null) {
                        continue;
                    }
                    final BigDecimal montant = operation.montant();
                    final boolean estVirement = operation.virement() != null;

                    if (TypeTransaction.RECETTE.equals(operation.typeTransaction())) {
                        if (!estVirement) {
                            recettes = recettes.add(montant);
                        }
                        mouvementSoldeJour = mouvementSoldeJour.add(montant);
                    } else if (TypeTransaction.DEPENSE.equals(operation.typeTransaction())) {
                        if (!estVirement) {
                            depenses = depenses.add(montant);
                        }
                        mouvementSoldeJour = mouvementSoldeJour.subtract(montant);
                    }
                }
            }

            // Intérêts de quinzaine : comptés en recettes (hors virement) et dans le solde du jour
            BigDecimal interetsJour = BigDecimal.ZERO;
            if (!compte.taux_interets().isEmpty()
                    && (curseur.getDayOfMonth() == Interet.PREMIERE_QUINZAINE
                    || curseur.getDayOfMonth() == Interet.DEUXIEME_QUINZAINE)) {
                final BigDecimal baseInterets = avantDateLimite
                        ? soldeSansPerequation.add(mouvementSoldeJour)
                        : soldeSansPerequation;
                final BigDecimal calcul = appliquerInterets(compte, baseInterets, curseur);
                if (calcul != null && calcul.compareTo(BigDecimal.ZERO) > 0) {
                    interetsJour = calcul;
                    recettes = recettes.add(interetsJour);
                }
            }

            if (avantDateLimite) {
                soldeSansPerequation = GestionEuros.arrondirEuros(
                        soldeSansPerequation.add(mouvementSoldeJour).add(interetsJour));
            }

            curseur = curseur.plusDays(1);
        }

        final BigDecimal delta;
        if (derniereManuelleOpt.isPresent()) {
            delta = GestionEuros.arrondirEuros(
                    derniereManuelleOpt.get().montant_reel().subtract(soldeSansPerequation));
        } else {
            delta = GestionEuros.arrondirEuros(BigDecimal.ZERO);
        }

        final BigDecimal recettesArrondies = GestionEuros.arrondirEuros(recettes);
        final BigDecimal depensesArrondies = GestionEuros.arrondirEuros(depenses);

        final ResumeAnnuelCompte resumeAnnuelCompte = new ResumeAnnuelCompte(
                compteId,
                dateResultat,
                delta,
                recettesArrondies,
                depensesArrondies
        );
        resultatDeltaAnnuelMap.put(compteId,
                resumeAnnuelCompte);
        return resumeAnnuelCompte;
    }

    private BigDecimal determinerSoldeDepartDebutAnnee(final Compte compte,
                                                       final LocalDate debutAnnee) {
        final Optional<Perequation> perequationAutoOpt =
                jfxMetierInterface.dernierPerequationAvantDate(compte.id(), debutAnnee,
                        Optional.of(Boolean.TRUE));
        if (perequationAutoOpt.isPresent()) {
            return perequationAutoOpt.get().montant_reel();
        }
        return compte.balance_initial() != null ? compte.balance_initial() : BigDecimal.ZERO;
    }

    BigDecimal appliquerInterets(final Compte compte, final BigDecimal balanceCourante,
                                 final LocalDate curseur) {
        return interet.calculInteretQuinzaine(compte, balanceCourante, curseur);
    }

    public ResultatDeltaAnnuel calculerDeltaDerniereCorrection(final long compteId,
                                                               final LocalDate dateReference) {
//        if (resultatDeltaAnnuelMap.containsKey(compteId)) {
//            return resultatDeltaAnnuelMap.get(compteId);
//        }
        final Compte compte = jfxMetierInterface.recupererCompte(compteId).orElseThrow();
        final LocalDate debut = LocalDate.of(dateReference.getYear(), Month.JANUARY, 1);
        final LocalDate fin = LocalDate.of(dateReference.getYear(), Month.DECEMBER, 31);
        // Recupere le dernier Perequation manuelle de l'année
        final Optional<Perequation> dernierExistant =
                jfxMetierInterface.dernierPerequationAvantDate(compteId, fin,
                        Optional.of(Boolean.FALSE));
        if (dernierExistant.isEmpty()) {
            final ResultatDeltaAnnuel resultatDeltaAnnuel =
                    new ResultatDeltaAnnuel(compteId, GestionEuros.arrondirEuros(BigDecimal.ZERO),
                            fin);
            //resultatDeltaAnnuelMap.put(compteId, resultatDeltaAnnuel);
            return resultatDeltaAnnuel;
        }
        final Perequation dernierPerequationManuelle = dernierExistant.get();
        final LocalDate dateLimite = dernierPerequationManuelle.date();
        // Recupere les péréquations de l'année pour chercher la dernière automatique
        final List<Perequation> perequations =
                jfxMetierInterface.listerPerequationsPourCompte(compteId, debut, fin,
                        Optional.empty());
        Perequation departPerequation = null;
        // Trouve la dernière péréquation automatique, sans manuelle entre
        for (final Perequation perequation : perequations) {
            if (perequation.isAutomatique()) {
                departPerequation = perequation;
            } else {
                break;
            }
        }
        final LocalDate dateDebut;
        BigDecimal solde;
        if (departPerequation == null) {
            // Aucune => au début du compte
            final Optional<Perequation> premierOpt =
                    jfxMetierInterface.dernierPerequationAvantDate(compteId, debut,
                            Optional.of(Boolean.TRUE));
            if (premierOpt.isEmpty()) {
                dateDebut = compte.dateDebut();
                solde = compte.balance_initial();
            } else {
                // avant l'année
                final Perequation premier = premierOpt.get();
                dateDebut = premier.date();
                solde = premier.montant_reel();
            }
        } else {
            // Trouvée
            dateDebut = departPerequation.date();
            solde = departPerequation.montant_reel();
        }
        solde = calculSoldeAvantDateSansPerequationsManuelle(compte, dateDebut, dateLimite, solde);
        // On a le solde fictif à comparer au soldé imposé
        final ResultatDeltaAnnuel resultatDeltaAnnuel = new ResultatDeltaAnnuel(compteId,
                GestionEuros.arrondirEuros(
                        dernierPerequationManuelle.montant_reel().subtract(solde)), fin);
        //resultatDeltaAnnuelMap.put(compteId, resultatDeltaAnnuel);
        return resultatDeltaAnnuel;
    }

    BigDecimal calculSoldeAvantDateSansPerequationsManuelle(final Compte compte,
                                                            final LocalDate debut,
                                                            final LocalDate dateLimite,
                                                            final BigDecimal solde) {
        BigDecimal balanceCompte = solde;
        LocalDate curseur = debut;
        while (curseur.isBefore(dateLimite)) {
            balanceCompte = operationsParJourParCompte(compte, curseur, balanceCompte);
            // Jour suivant
            curseur = curseur.plusDays(1);
        }
        return GestionEuros.arrondirEuros(balanceCompte);
    }

    BigDecimal operationsParJourParCompte(final Compte compte, final LocalDate curseur,
                                          final BigDecimal balanceCompte) {
        // Recupérer l'ensemble des opérations pour la date curseur
        final List<Operation> operationsJour =
                jfxMetierInterface.recupererOperationsADate(compte.id(), curseur);
        BigDecimal balance = balanceCompte;
        if (!operationsJour.isEmpty()) {
            // Appliquer les opérations/ compte et calculer le nouveau solde du jour et
            // enregistrer la liste des opérations concernées / compte
            balance = appliquerLesOperations(operationsJour, balance);
        }
        if (!compte.taux_interets().isEmpty()) {
            // Calcul des intérêts
            balance = calculDesInterets(compte, curseur, balance);
        }
        return balance;
    }

    BigDecimal appliquerLesOperations(final List<Operation> operationsJour,
                                      final BigDecimal balance) {
        BigDecimal balanceCourante = balance;
        for (final Operation operation : operationsJour) {
            if (operation.typeTransaction().equals(TypeTransaction.DEPENSE)) {
                balanceCourante = balanceCourante.subtract(operation.montant());
            } else if (operation.typeTransaction().equals(TypeTransaction.RECETTE)) {
                balanceCourante = balanceCourante.add(operation.montant());
            }
        }
        return GestionEuros.arrondirEuros(balanceCourante);
    }

    BigDecimal calculDesInterets(final Compte compte, final LocalDate curseur,
                                 final BigDecimal balance) {
        BigDecimal balanceCourante = balance;
        if (curseur.getDayOfMonth() == Interet.PREMIERE_QUINZAINE ||
                curseur.getDayOfMonth() == Interet.DEUXIEME_QUINZAINE) {
            final BigDecimal interets = appliquerInterets(compte, balanceCourante, curseur);
            final boolean isValideInteret = interets.compareTo(BigDecimal.ZERO) > 0;
            if (isValideInteret) {
                balanceCourante = balanceCourante.add(interets);
            }
        }
        return GestionEuros.arrondirEuros(balanceCourante);
    }
}
