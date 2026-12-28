package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeTransaction;
import org.famille.finances.metier.outils.GestionEuros;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.famille.finances.application.transverse.OutilsJfx.ID_EMPTY;

/**
 * Calcul et persistance synchronisée des intérêts de quinzaine (avec gestion du cache en mémoire).
 */
@ApplicationScoped
public class CalculInteretsQuinzaine {

    public static final String LIBELLE_INTERETS = "Intérêts de la quinzaine";

    private final Interet interet;
    private final JfxMetierInterface jfxMetierInterface;

    public CalculInteretsQuinzaine(final Interet interet,
                                   final JfxMetierInterface jfxMetierInterface) {
        this.interet = interet;
        this.jfxMetierInterface = jfxMetierInterface;
    }

    public BigDecimal calculerMontantQuinzaine(final Compte compte,
                                               final BigDecimal balanceCourante,
                                               final LocalDate curseur) {
        if (compte.type() == TypeCompte.EMPRUNT && balanceCourante != null
                && balanceCourante.compareTo(BigDecimal.ZERO) >= 0) {
            return BigDecimal.ZERO.setScale(GestionEuros.SCALE_EUROS, GestionEuros.ROUNDING);
        }
        return interet.calculInteretQuinzaine(compte, balanceCourante, curseur);
    }

    public Perequation synchroniserInteret(final Compte compte,
                                           final LocalDate curseur,
                                           final Perequation interetExistant,
                                           final BigDecimal interets,
                                           final boolean isValideInteret,
                                           final Map<LocalDate, Perequation> interetsCache,
                                           final Map<LocalDate, Perequation> perequationsCache) {
        if (interetExistant != null && interetExistant.montantReel().compareTo(interets) != 0) {
            if (!isValideInteret) {
                jfxMetierInterface.supprimerInteretsEtPerequationsDuLendemain(compte.id(), curseur);
                purgerCachesAPartirDe(curseur.plusDays(1), interetsCache, perequationsCache);
                return null;
            }
            return mettreAJourOuInserer(compte, curseur, interetExistant, interets, interetsCache);
        }
        if (interetExistant == null && isValideInteret) {
            final Perequation cree = jfxMetierInterface.creerPerequationOuInteret(
                    new Perequation(ID_EMPTY, compte.id(), curseur, interets, LIBELLE_INTERETS,
                            TypeTransaction.INTERET, true));
            if (interetsCache != null) {
                interetsCache.put(curseur, cree);
            }
            return cree;
        }
        return interetExistant;
    }

    private Perequation mettreAJourOuInserer(final Compte compte,
                                             final LocalDate curseur,
                                             final Perequation interetExistant,
                                             final BigDecimal interets,
                                             final Map<LocalDate, Perequation> interetsCache) {
        Perequation interetNouveau = new Perequation(interetExistant.id(), interetExistant.idCompte(),
                interetExistant.date(), interets, interetExistant.libelle(),
                interetExistant.type(), interetExistant.isAutomatique());
        try {
            jfxMetierInterface.mettreAJourPerequationOuInteret(interetNouveau);
        } catch (final NoSuchElementException ex) {
            interetNouveau = jfxMetierInterface.creerPerequationOuInteret(
                    new Perequation(ID_EMPTY, compte.id(), curseur, interets,
                            interetExistant.libelle(), interetExistant.type(),
                            interetExistant.isAutomatique()));
        }
        if (interetsCache != null) {
            interetsCache.put(curseur, interetNouveau);
        }
        return interetNouveau;
    }

    private void purgerCachesAPartirDe(final LocalDate dateMin,
                                       final Map<LocalDate, Perequation> interetsCache,
                                       final Map<LocalDate, Perequation> perequationsCache) {
        if (interetsCache != null) {
            interetsCache.keySet().removeIf(d -> !d.isBefore(dateMin));
        }
        if (perequationsCache != null) {
            perequationsCache.keySet().removeIf(d -> !d.isBefore(dateMin));
        }
    }
}
