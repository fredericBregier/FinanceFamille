package org.famille.finances.backend;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.famille.finances.backend.compte.CompteEntity;
import org.famille.finances.backend.compte.TauxEntity;
import org.famille.finances.backend.nature.NatureEntity;
import org.famille.finances.backend.operation.OperationEntity;
import org.famille.finances.backend.perequation.PerequationEntity;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@ApplicationScoped
public class ExportJsonService {

    public static final int FORMAT_VERSION = 1;

    private final EntityManager em;

    public ExportJsonService(final EntityManager em) {
        this.em = Objects.requireNonNull(em, "em ne doit pas etre null");
    }

    @ActivateRequestContext
    @Transactional
    public Path exportToFile(final Path targetFile) throws IOException {
        Objects.requireNonNull(targetFile, "targetFile ne doit pas etre null");
        final String json = exportToJson();
        final Path parent = targetFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(targetFile, json, StandardCharsets.UTF_8);
        return targetFile;
    }

    @ActivateRequestContext
    @Transactional
    public String exportToJson() {
        final List<NatureEntity> natures = em.createQuery(
                        "SELECT n FROM NatureEntity n ORDER BY n.id ASC", NatureEntity.class)
                .getResultList();
        final List<CompteEntity> comptes = em.createQuery(
                        "SELECT c FROM CompteEntity c ORDER BY c.id ASC", CompteEntity.class)
                .getResultList();
        final List<TauxEntity> taux = em.createQuery(
                        "SELECT t FROM TauxEntity t ORDER BY t.id ASC", TauxEntity.class)
                .getResultList();
        final List<OperationEntity> operations = em.createQuery(
                        "SELECT o FROM OperationEntity o ORDER BY o.id ASC", OperationEntity.class)
                .getResultList();
        final List<PerequationEntity> perequations = em.createQuery(
                        "SELECT p FROM PerequationEntity p ORDER BY p.id ASC",
                        PerequationEntity.class)
                .getResultList();

        final StringBuilder sb = new StringBuilder(16_384);
        sb.append("{\n");
        sb.append("  \"formatVersion\": ").append(FORMAT_VERSION).append(",\n");
        sb.append("  \"exportedAt\": ").append(jsonString(Instant.now().toString())).append(",\n");
        sb.append("  \"source\": \"quarkus-h2\",\n");

        // Natures
        sb.append("  \"natures\": [");
        for (int i = 0; i < natures.size(); i++) {
            final NatureEntity n = natures.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\n");
            sb.append("      \"id\": ").append(n.getId()).append(",\n");
            sb.append("      \"libelle\": ").append(jsonString(n.getLibelle())).append("\n");
            sb.append("    }");
        }
        sb.append(natures.isEmpty() ? "]\n" : "\n  ]\n");

        // Comptes
        sb.append("  ,\"comptes\": [");
        for (int i = 0; i < comptes.size(); i++) {
            final CompteEntity c = comptes.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\n");
            sb.append("      \"id\": ").append(c.getId()).append(",\n");
            sb.append("      \"nom\": ").append(jsonString(c.getNom())).append(",\n");
            sb.append("      \"balanceInitial\": ").append(jsonDecimal(c.getBalanceInitial()))
                    .append(",\n");
            sb.append("      \"dateDebut\": ").append(jsonDate(c.getDateDebut())).append(",\n");
            sb.append("      \"type\": ").append(jsonEnum(c.getType())).append("\n");
            sb.append("    }");
        }
        sb.append(comptes.isEmpty() ? "]\n" : "\n  ]\n");

        // Taux
        sb.append("  ,\"taux\": [");
        for (int i = 0; i < taux.size(); i++) {
            final TauxEntity t = taux.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\n");
            sb.append("      \"id\": ").append(t.getId()).append(",\n");
            sb.append("      \"idCompte\": ").append(t.getIdCompte()).append(",\n");
            sb.append("      \"dateTaux\": ").append(jsonDate(t.getDateTaux())).append(",\n");
            sb.append("      \"taux\": ").append(jsonDecimal(t.getTaux())).append("\n");
            sb.append("    }");
        }
        sb.append(taux.isEmpty() ? "]\n" : "\n  ]\n");

        // Operations
        sb.append("  ,\"operations\": [");
        for (int i = 0; i < operations.size(); i++) {
            final OperationEntity o = operations.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\n");
            sb.append("      \"id\": ").append(o.getId()).append(",\n");
            sb.append("      \"idCompte\": ").append(o.getIdCompte()).append(",\n");
            sb.append("      \"idNature\": ").append(o.getIdNature()).append(",\n");
            sb.append("      \"label\": ").append(jsonString(o.getLabel())).append(",\n");
            sb.append("      \"montant\": ").append(jsonDecimal(o.getMontant())).append(",\n");
            sb.append("      \"typeTransaction\": ").append(jsonEnum(o.getTypeTransaction()))
                    .append(",\n");
            sb.append("      \"typeFrequence\": ").append(jsonEnum(o.getTypeFrequence()))
                    .append(",\n");
            sb.append("      \"frequence\": ").append(o.getFrequence()).append(",\n");
            sb.append("      \"debut\": ").append(jsonDate(o.getDebut())).append(",\n");
            sb.append("      \"fin\": ").append(jsonDate(o.getFin())).append(",\n");
            sb.append("      \"virement\": ").append(jsonUuid(o.getVirement())).append("\n");
            sb.append("    }");
        }
        sb.append(operations.isEmpty() ? "]\n" : "\n  ]\n");

        // Perequations
        sb.append("  ,\"perequations\": [");
        for (int i = 0; i < perequations.size(); i++) {
            final PerequationEntity p = perequations.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\n    {\n");
            sb.append("      \"id\": ").append(p.getId()).append(",\n");
            sb.append("      \"idCompte\": ").append(p.getIdCompte()).append(",\n");
            sb.append("      \"date\": ").append(jsonDate(p.getDate())).append(",\n");
            sb.append("      \"montantReel\": ").append(jsonDecimal(p.getMontantReel()))
                    .append(",\n");
            sb.append("      \"libelle\": ").append(jsonString(p.getLibelle())).append(",\n");
            sb.append("      \"type\": ").append(jsonEnum(p.getType())).append(",\n");
            sb.append("      \"isAutomatique\": ").append(p.isAutomatique()).append("\n");
            sb.append("    }");
        }
        sb.append(perequations.isEmpty() ? "]\n" : "\n  ]\n");

        sb.append("}\n");
        return sb.toString();
    }

    private static String jsonString(final String value) {
        if (value == null) {
            return "null";
        }
        final StringBuilder out = new StringBuilder(value.length() + 2);
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            final char ch = value.charAt(i);
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        out.append(String.format("\\u%04x", (int) ch));
                    } else {
                        out.append(ch);
                    }
                }
            }
        }
        out.append('"');
        return out.toString();
    }

    private static String jsonDecimal(final BigDecimal value) {
        return value == null ? "null" : jsonString(value.toPlainString());
    }

    private static String jsonDate(final LocalDate value) {
        return value == null ? "null" : jsonString(value.toString());
    }

    private static String jsonEnum(final Enum<?> value) {
        return value == null ? "null" : jsonString(value.name());
    }

    private static String jsonUuid(final UUID value) {
        return value == null ? "null" : jsonString(value.toString());
    }
}
