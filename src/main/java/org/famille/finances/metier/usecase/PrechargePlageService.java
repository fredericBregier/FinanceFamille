package org.famille.finances.metier.usecase;

import jakarta.enterprise.context.ApplicationScoped;
import org.famille.finances.metier.dto.Compte;
import org.famille.finances.metier.dto.Operation;
import org.famille.finances.metier.dto.Perequation;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.proxy.JfxMetierInterface;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Charge en une passe par compte les opérations, péréquations et intérêts d'une plage de dates.
 */
@ApplicationScoped
public class PrechargePlageService {

    private final JfxMetierInterface jfxMetierInterface;

    public PrechargePlageService(final JfxMetierInterface jfxMetierInterface) {
        this.jfxMetierInterface = jfxMetierInterface;
    }

    public CalculParMois.DonneesPlagePrechargees precharger(final Compte compte,
                                                            final LocalDate dateDebut,
                                                            final LocalDate dateFinInclusive) {
        final List<Operation> operationsPlage =
                jfxMetierInterface.recupererOperationsPlage(compte.id(), dateDebut,
                        dateFinInclusive);
        final List<Perequation> perequationsPlage =
                jfxMetierInterface.listerPerequationsPlage(compte.id(), dateDebut,
                        dateFinInclusive);

        final Map<LocalDate, Perequation> perequationsParDate = new HashMap<>();
        for (final Perequation p : perequationsPlage) {
            perequationsParDate.put(p.date(), p);
        }

        final Map<LocalDate, Perequation> interetsParDate = new HashMap<>();
        if (!compte.tauxInterets().isEmpty()) {
            final List<Perequation> interetsPlage =
                    jfxMetierInterface.listerInteretsPlage(compte.id(), dateDebut,
                            dateFinInclusive);
            for (final Perequation interetRow : interetsPlage) {
                interetsParDate.put(interetRow.date(), interetRow);
            }
        }

        final Map<LocalDate, List<Operation>> opsUniquesParDate = new HashMap<>();
        final List<Operation> opsRecurrentes = new ArrayList<>();
        for (final Operation op : operationsPlage) {
            if (op.typeFrequence() == TypeFrequence.UNIQUE) {
                if (op.debut() != null) {
                    opsUniquesParDate.computeIfAbsent(op.debut(), k -> new ArrayList<>()).add(op);
                }
            } else {
                opsRecurrentes.add(op);
            }
        }

        return new CalculParMois.DonneesPlagePrechargees(compte, perequationsParDate,
                interetsParDate, opsUniquesParDate, opsRecurrentes);
    }
}
