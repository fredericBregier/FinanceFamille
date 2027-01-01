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
    private record CleDeltaAnnuel(long compteId, int annee) {
    }

    private final Map<CleDeltaAnnuel, ResumeAnnuelCompte> resultatDeltaAnnuelMap =
            new ConcurrentHashMap<>();
    private final Map<Long, NavigableMap<YearMonth, EntreeCacheProjectionMois>>
            cacheProjectionParCompte = new ConcurrentHashMap<>();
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
        if (dateDeModification == null) {
            resultatDeltaAnnuelMap.keySet().removeIf(cle -> cle.compteId() == compteId);
        } else {
            final LocalDate limite = dateDeModification.minusDays(1);
            resultatDeltaAnnuelMap.entrySet().removeIf(
                    entry -> entry.getKey().compteId() == compteId &&
                            entry.getValue().dateReference().isAfter(limite));
        }
        statistiquesDepensesNatureService.invaliderCacheCompte(compteId);
        invaliderCacheProjectionCompte(compteId, dateDeModification);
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

    public ResumeAnnuelCompte calculerResumeAnnuelCompte(final long compteId,
                                                         final LocalDate dateReference) {
        final int annee = dateReference.getYear();
        final CleDeltaAnnuel cle = new CleDeltaAnnuel(compteId, annee);
        final ResumeAnnuelCompte enCache = resultatDeltaAnnuelMap.get(cle);
        if (enCache != null) {
            return enCache;
        }
        final LocalDate debutAnnee = LocalDate.of(annee, Month.JANUARY, 1);
        final LocalDate finAnnee = LocalDate.of(annee, Month.DECEMBER, 31);

        final Compte compte = jfxMetierInterface.recupererCompte(compteId).orElseThrow();
        final Optional<Perequation> derniereManuelleOpt =
                jfxMetierInterface.dernierPerequationAvantDate(compteId, finAnnee,
                        Optional.of(Boolean.FALSE)).filter(p -> !p.date().isBefore(debutAnnee));

        final LocalDate dateLimite = derniereManuelleOpt.map(Perequation::date).orElse(null);
        final LocalDate dateResultat = dateLimite != null ? dateLimite : finAnnee;

        BigDecimal soldeSansPerequation = determinerSoldeDepartDebutAnnee(compte, debutAnnee);
        BigDecimal recettes = BigDecimal.ZERO;
        BigDecimal depenses = BigDecimal.ZERO;

        LocalDate curseur = debutAnnee;
        while (!curseur.isAfter(finAnnee)) {
            final boolean avantDateLimite = dateLimite != null && curseur.isBefore(dateLimite);
            final CumulJour cumulJour = cumulerOperationsJour(compteId, curseur);
            recettes = recettes.add(cumulJour.recettes());
            depenses = depenses.add(cumulJour.depenses());

            final BigDecimal interetsJour =
                    calculerInteretsJourSiApplicable(compte, curseur, avantDateLimite,
                            soldeSansPerequation, cumulJour.mouvementSolde());
            recettes = recettes.add(interetsJour);

            if (avantDateLimite) {
                soldeSansPerequation = GestionEuros.arrondirEuros(
                        soldeSansPerequation.add(cumulJour.mouvementSolde()).add(interetsJour));
            }
            curseur = curseur.plusDays(1);
        }

        final BigDecimal delta = calculerDeltaFinal(derniereManuelleOpt, soldeSansPerequation);
        final ResumeAnnuelCompte resumeAnnuelCompte =
                new ResumeAnnuelCompte(compteId, dateResultat, delta,
                        GestionEuros.arrondirEuros(recettes), GestionEuros.arrondirEuros(depenses));
        resultatDeltaAnnuelMap.put(cle, resumeAnnuelCompte);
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

    private CumulJour cumulerOperationsJour(final long compteId, final LocalDate curseur) {
        final List<Operation> operationsJour =
                jfxMetierInterface.recupererOperationsADate(compteId, curseur);
        BigDecimal recettes = BigDecimal.ZERO;
        BigDecimal depenses = BigDecimal.ZERO;
        BigDecimal mouvementSolde = BigDecimal.ZERO;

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
                mouvementSolde = mouvementSolde.add(montant);
            } else if (TypeTransaction.DEPENSE.equals(operation.typeTransaction())) {
                if (!estVirement) {
                    depenses = depenses.add(montant);
                }
                mouvementSolde = mouvementSolde.subtract(montant);
            }
        }
        return new CumulJour(recettes, depenses, mouvementSolde);
    }

    private BigDecimal calculerInteretsJourSiApplicable(final Compte compte,
                                                        final LocalDate curseur,
                                                        final boolean avantDateLimite,
                                                        final BigDecimal soldeSansPerequation,
                                                        final BigDecimal mouvementSoldeJour) {
        if (compte.tauxInterets().isEmpty() || !estDateQuinzaine(curseur)) {
            return BigDecimal.ZERO;
        }
        final BigDecimal baseInterets =
                avantDateLimite ? soldeSansPerequation.add(mouvementSoldeJour) :
                        soldeSansPerequation;
        final BigDecimal calcul = appliquerInterets(compte, baseInterets, curseur);
        return (calcul != null && calcul.compareTo(BigDecimal.ZERO) > 0) ? calcul : BigDecimal.ZERO;
    }

    private static BigDecimal calculerDeltaFinal(final Optional<Perequation> derniereManuelleOpt,
                                                 final BigDecimal soldeSansPerequation) {
        return derniereManuelleOpt.map(
                        p -> GestionEuros.arrondirEuros(p.montantReel().subtract(soldeSansPerequation)))
                .orElseGet(() -> GestionEuros.arrondirEuros(BigDecimal.ZERO));
    }

    private boolean estVirementNatureVirement(final Operation operation) {
        return operation.virement() != null &&
                operation.idNature() == ConfigurationFinancesService.ID_VIREMENT_OPERATION;
    }

    private static boolean estDateQuinzaine(final LocalDate date) {
        return date.getDayOfMonth() == Interet.PREMIERE_QUINZAINE ||
                date.getDayOfMonth() == Interet.DEUXIEME_QUINZAINE;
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

    public Optional<NavigableMap<YearMonth, EntreeCacheProjectionMois>> recupererCacheProjectionPlage(
            final long compteId, final YearMonth moisDebut, final YearMonth moisFin) {
        final var map = cacheProjectionParCompte.get(compteId);
        if (map == null) {
            return Optional.empty();
        }
        synchronized (map) {
            YearMonth courant = moisDebut;
            final var extrait = new TreeMap<YearMonth, EntreeCacheProjectionMois>();
            while (!courant.isAfter(moisFin)) {
                final EntreeCacheProjectionMois entree = map.get(courant);
                if (entree == null) {
                    return Optional.empty();
                }
                extrait.put(courant, entree);
                courant = courant.plusMonths(1);
            }
            return Optional.of(extrait);
        }
    }

    public void mettreEnCacheProjectionCompte(final long compteId,
                                              final Map<YearMonth, EntreeCacheProjectionMois> entrees) {
        if (entrees == null || entrees.isEmpty()) {
            return;
        }
        final var map = cacheProjectionParCompte.computeIfAbsent(compteId, _ -> new TreeMap<>());
        synchronized (map) {
            map.putAll(entrees);
        }
    }

    private record CumulJour(BigDecimal recettes, BigDecimal depenses, BigDecimal mouvementSolde) {
    }

    public record EntreeCacheProjectionMois(BigDecimal soldeDebutMois, boolean passageNegatif) {
    }
}