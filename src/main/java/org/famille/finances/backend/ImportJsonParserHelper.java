package org.famille.finances.backend;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Fonctions utilitaires de lecture sécurisée de nœuds JSON pour l'import (Jackson 3 / Quarkus 4).
 */
public final class ImportJsonParserHelper {

    private ImportJsonParserHelper() {
    }

    public static String texteOptionnel(final JsonNode node, final String champ) {
        if (node == null || !node.has(champ) || node.get(champ).isNull()) {
            return null;
        }
        final String valeur = node.get(champ).asText();
        return valeur.isBlank() ? null : valeur.trim();
    }

    public static LocalDate dateOptionnelle(final JsonNode node, final String champ) {
        final String texte = texteOptionnel(node, champ);
        return texte == null ? null : LocalDate.parse(texte);
    }

    public static BigDecimal decimalOuZero(final JsonNode node, final String champ) {
        final String texte = texteOptionnel(node, champ);
        return texte == null ? BigDecimal.ZERO : new BigDecimal(texte);
    }

    public static UUID uuidOptionnel(final JsonNode node, final String champ) {
        final String texte = texteOptionnel(node, champ);
        return texte == null ? null : UUID.fromString(texte);
    }
}
