package org.famille.finances.backend;

import tools.jackson.databind.JsonNode;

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
        final String valeur = node.get(champ).asString();
        return valeur.isBlank() ? null : valeur.trim();
    }
}
