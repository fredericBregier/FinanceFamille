package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.ResumeAnnuelCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.outils.GestionEuros;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class CalculDeltaAjustement {
    private final Map<Long, ResumeAnnuelCompte> resultatDeltaAnnuelMap = new ConcurrentHashMap<>();
    private final Map<Long, NavigableMap<YearMonth, EntreeCacheProjectionMois>>
            cacheProjectionParCompte = new ConcurrentHashMap<>();

    public record EntreeCacheProjectionMois(
            java.math.BigDecimal soldeDebutMois,
            boolean passageNegatif
    ) {}
    private final JfxMetierInterface jfxMetierInterface;
    private final Interet interet;
    private final StatistiquesDepensesNatureService statistiquesDepensesNatureService;

    public CalculDeltaAjustement(final Interet interet,
                                 final StatistiquesDepensesNatureService statistiquesDepensesNatureService,
                                 final JfxMetierInterface jfxMetierInterface) {
        this.jfxMetierInterface = jfxMetierInterface;
        this.interet = interet;
        this.statistiquesDepensesNatureService = statistiquesDepensesNatureService;
    }

    public void invalideDeltaCompte(final long compteId, final LocalDate dateDeModification) {
        final ResumeAnnuelCompte resultatDeltaAnnuel = resultatDeltaAnnuelMap.get(compteId);
        if (resultatDeltaAnnuel != null &&
                resultatDeltaAnnuel.dateReference().isAfter(dateDeModification.minusDays(1))) {
            resultatDeltaAnnuelMap.remove(compteId);
        }
        statistiquesDepensesNatureService.invaliderCacheCompte(compteId);
        invaliderCacheProjectionCompte(compteId, dateDeModification);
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
                    final boolean estVirement = estVirementNatureVirement(operation);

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
            if (!compte.tauxInterets().isEmpty() &&
                    (curseur.getDayOfMonth() == Interet.PREMIERE_QUINZAINE ||
                            curseur.getDayOfMonth() == Interet.DEUXIEME_QUINZAINE)) {
                final BigDecimal baseInterets =
                        avantDateLimite ? soldeSansPerequation.add(mouvementSoldeJour) :
                                soldeSansPerequation;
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
                    derniereManuelleOpt.get().montantReel().subtract(soldeSansPerequation));
        } else {
            delta = GestionEuros.arrondirEuros(BigDecimal.ZERO);
        }

        final BigDecimal recettesArrondies = GestionEuros.arrondirEuros(recettes);
        final BigDecimal depensesArrondies = GestionEuros.arrondirEuros(depenses);

        final ResumeAnnuelCompte resumeAnnuelCompte =
                new ResumeAnnuelCompte(compteId, dateResultat, delta, recettesArrondies,
                        depensesArrondies);
        resultatDeltaAnnuelMap.put(compteId, resumeAnnuelCompte);
        return resumeAnnuelCompte;
    }

    private BigDecimal determinerSoldeDepartDebutAnnee(final Compte compte,
                                                       final LocalDate debutAnnee) {
        final Optional<Perequation> perequationAutoOpt =
                jfxMetierInterface.dernierPerequationAvantDate(compte.id(), debutAnnee,
                        Optional.of(Boolean.TRUE));
        if (perequationAutoOpt.isPresent()) {
            return perequationAutoOpt.get().montantReel();
        }
        return compte.balanceInitial() != null ? compte.balanceInitial() : BigDecimal.ZERO;
    }

    private boolean estVirementNatureVirement(final Operation operation) {
        return operation.virement() != null &&
                operation.idNature() == ConfigurationFinancesService.ID_VIREMENT_OPERATION;
    }

    BigDecimal appliquerInterets(final Compte compte, final BigDecimal balanceCourante,
                                 final LocalDate curseur) {
        return interet.calculInteretQuinzaine(compte, balanceCourante, curseur);
    }

    /**
     * Vide intégralement le cache (ex. après suppression de nature ou nettoyage manuel).
     */
    public void viderCache() {
        resultatDeltaAnnuelMap.clear();
        cacheProjectionParCompte.clear();
    }

    public void invaliderCacheProjectionCompte(final long compteId,
                                               final LocalDate dateDeModification) {
        final var map = cacheProjectionParCompte.get(compteId);
        if (map == null) {
            return;
        }
        if (dateDeModification == null) {
            cacheProjectionParCompte.remove(compteId);
            return;
        }
        final YearMonth moisModif = YearMonth.from(dateDeModification);
        synchronized (map) {
            map.tailMap(moisModif, true).clear();
            if (map.isEmpty()) {
                cacheProjectionParCompte.remove(compteId);
            }
        }
    }

    public java.util.Optional<NavigableMap<YearMonth, EntreeCacheProjectionMois>>
            recupererCacheProjectionPlage(final long compteId,
                                          final YearMonth moisDebut,
                                          final YearMonth moisFin) {
        final var map = cacheProjectionParCompte.get(compteId);
        if (map == null) {
            return java.util.Optional.empty();
        }
        synchronized (map) {
            YearMonth courant = moisDebut;
            final var extrait = new TreeMap<YearMonth, EntreeCacheProjectionMois>();
            while (!courant.isAfter(moisFin)) {
                final EntreeCacheProjectionMois entree = map.get(courant);
                if (entree == null) {
                    return java.util.Optional.empty();
                }
                extrait.put(courant, entree);
                courant = courant.plusMonths(1);
            }
            return java.util.Optional.of(extrait);
        }
    }

    public void mettreEnCacheProjectionCompte(
            final long compteId,
            final java.util.Map<YearMonth, EntreeCacheProjectionMois> entrees) {
        if (entrees == null || entrees.isEmpty()) {
            return;
        }
        final var map = cacheProjectionParCompte.computeIfAbsent(
                compteId, k -> new TreeMap<>());
        synchronized (map) {
            map.putAll(entrees);
        }
    }
}