package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.PointProjectionMensuel;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class ServiceProjection {

    private final CalculParMois calculParMois;
    private final JfxMetierInterface jfxMetierInterface;

    public ServiceProjection(final CalculParMois calculParMois,
                             final JfxMetierInterface jfxMetierInterface) {
        this.calculParMois = Objects.requireNonNull(calculParMois);
        this.jfxMetierInterface = jfxMetierInterface;
    }

    /**
     * Calcule (en persistant les péréquations/intérêts manquants) et retourne
     * le solde au 1er de chaque mois sur [moisDebut..moisFin] pour les comptes demandés.
     *
     * @param compteIds identifiants des comptes cibles (1 ou plusieurs)
     * @param moisDebut premier mois inclus de la projection
     * @param moisFin   dernier mois inclus de la projection
     */
    @Transactional
    public List<PointProjectionMensuel> projeterSoldesDebutMois(final Collection<Long> compteIds,
                                                                final YearMonth moisDebut,
                                                                final YearMonth moisFin) {
        Objects.requireNonNull(compteIds, "compteIds ne doit pas être null");
        Objects.requireNonNull(moisDebut, "moisDebut ne doit pas être null");
        Objects.requireNonNull(moisFin, "moisFin ne doit pas être null");

        if (moisFin.isBefore(moisDebut)) {
            throw new IllegalArgumentException("moisFin doit être >= moisDebut");
        }
        if (compteIds.isEmpty()) {
            return List.of();
        }

        final LocalDate borneDebut = moisDebut.atDay(1);
        final LocalDate borneFin = moisFin.atDay(1);
        final List<Compte> comptes = chargerComptesTries(compteIds);
        final List<PointProjectionMensuel> resultats = new ArrayList<>();

        for (final Compte compte : comptes) {
            // 1. Calcule et persiste une seule fois les péréquations / intérêts manquants
            calculParMois.dernierPerequation(borneFin, compte.id());

            // 2. Relit directement les péréquations calculées sur [borneDebut .. borneFin]
            final List<Perequation> perequations =
                    jfxMetierInterface.listerPerequationsPourCompte(compte.id(), borneDebut,
                            borneFin, Optional.of(Boolean.TRUE));

            for (final Perequation p : perequations) {
                final YearMonth mois = YearMonth.from(p.date());
                resultats.add(new PointProjectionMensuel(compte.id(), compte.nom(), mois,
                        p.montant_reel()));
            }
        }
        return resultats;
    }

    private List<Compte> chargerComptesTries(final Collection<Long> compteIds) {
        return jfxMetierInterface.listerComptes().stream().filter(c -> compteIds.contains(c.id()))
                .toList();
    }
}