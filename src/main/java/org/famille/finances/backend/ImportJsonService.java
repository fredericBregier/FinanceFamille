package org.famille.finances.backend;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.persistence.EntityManager;
import org.famille.finances.backend.compte.CompteEntity;
import org.famille.finances.backend.compte.TauxEntity;
import org.famille.finances.backend.nature.NatureEntity;
import org.famille.finances.backend.operation.OperationEntity;
import org.famille.finances.backend.perequation.PerequationEntity;
import org.famille.finances.backend.perequation.PerequationRepository;
import org.famille.finances.configuration.ConfigurationFinancesService;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.dto.TypeFrequence;
import org.famille.finances.metier.dto.TypeTransaction;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

@ApplicationScoped
public class ImportJsonService {

    private static final Logger LOGGER = Logger.getLogger(ImportJsonService.class.getName());
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final EntityManager em;
    private final PerequationRepository perequationRepository;

    public ImportJsonService(final EntityManager em,
                             final PerequationRepository perequationRepository) {
        this.em = Objects.requireNonNull(em, "em ne doit pas être null");
        this.perequationRepository = Objects.requireNonNull(perequationRepository,
                "perequationRepository ne doit pas être null");
    }

    private static BigDecimal parseDecimal(final JsonNode node, final BigDecimal fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        final String text = node.asString("").trim();
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            return new BigDecimal(text);
        } catch (final NumberFormatException ex) {
            LOGGER.log(Level.WARNING, "Décimal invalide ignoré : {0}", text);
            return fallback;
        }
    }

    private static LocalDate parseDate(final JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        final String text = node.asString("").trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (final DateTimeParseException ex) {
            LOGGER.log(Level.WARNING, "LocalDate invalide ignorée : {0}", text);
            return null;
        }
    }

    private static <E extends Enum<E>> E parseEnum(final JsonNode node, final E[] values,
                                                   final E fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        if (node.isInt()) {
            final int idx = node.asInt();
            return (idx >= 0 && idx < values.length) ? values[idx] : fallback;
        }
        final String raw = node.asString("").trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            final int idx = Integer.parseInt(raw);
            if (idx >= 0 && idx < values.length) {
                return values[idx];
            }
        } catch (final NumberFormatException _) {
            // Nom d'enum textuel
        }
        for (final E v : values) {
            if (v.name().equalsIgnoreCase(raw)) {
                return v;
            }
        }
        return fallback;
    }

    private static UUID parseUuid(final JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        final String text = node.asString("").trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(text);
        } catch (final IllegalArgumentException ex) {
            LOGGER.log(Level.WARNING, "UUID invalide ignoré : {0}", text);
            return null;
        }
    }

    @ActivateRequestContext
    public ImportReport importFromFile(final Path sourceFile) throws IOException {
        Objects.requireNonNull(sourceFile, "sourceFile ne doit pas être null");
        final String json = Files.readString(sourceFile, StandardCharsets.UTF_8);
        return importFromJson(json);
    }

    @ActivateRequestContext
    public ImportReport importFromJson(final String jsonContent) {
        Objects.requireNonNull(jsonContent, "jsonContent ne doit pas être null");
        final JsonNode root = MAPPER.readTree(jsonContent);

        final Map<Long, Long> natureIdMap = new HashMap<>();
        final Map<Long, Long> compteIdMap = new HashMap<>();

        // Étape 1 : Remplacement complet (sans fusion) - purge ordonnée (inverse des FK)
        runInNewTx(() -> deleteTableAndCommit(PerequationEntity.class));
        runInNewTx(() -> deleteTableAndCommit(OperationEntity.class));
        runInNewTx(() -> deleteTableAndCommit(TauxEntity.class));
        runInNewTx(() -> deleteTableAndCommit(CompteEntity.class));
        runInNewTx(() -> deleteTableAndCommit(NatureEntity.class));

        // Étape 2 : Par table (dans l'ordre des FK) :
        //   reset séquence à 1 -> import -> reset séquence au MAX(id) + 1

        // 2.1 Natures (les 4 de base sont garanties et jamais réinsérées)
        runInNewTx(() -> restartSequenceAt("NATUREENTITY_SEQ", 1L));
        final int naturesCount = runInNewTx(() -> importNatures(root, natureIdMap));
        runInNewTx(() -> restartSequenceToMaxPlusOne("NATUREENTITY_SEQ", NatureEntity.class));

        // 2.2 Comptes
        runInNewTx(() -> restartSequenceAt("COMPTEENTITY_SEQ", 1L));
        final int comptesCount = runInNewTx(() -> importComptes(root, compteIdMap));
        runInNewTx(() -> restartSequenceToMaxPlusOne("COMPTEENTITY_SEQ", CompteEntity.class));

        // 2.3 Taux
        runInNewTx(() -> restartSequenceAt("TAUXENTITY_SEQ", 1L));
        final int tauxCount = runInNewTx(() -> importTaux(root, compteIdMap));
        runInNewTx(() -> restartSequenceToMaxPlusOne("TAUXENTITY_SEQ", TauxEntity.class));

        // 2.4 Opérations
        runInNewTx(() -> restartSequenceAt("OPERATIONENTITY_SEQ", 1L));
        final int operationsCount =
                runInNewTx(() -> importOperations(root, compteIdMap, natureIdMap));
        runInNewTx(() -> restartSequenceToMaxPlusOne("OPERATIONENTITY_SEQ", OperationEntity.class));

        // 2.5 Péréquations (on ignore les isAutomatique à l'import, puis nettoyage complet
        //     des automatiques et recalage de la séquence)
        runInNewTx(() -> restartSequenceAt("PEREQUATIONENTITY_SEQ", 1L));
        final int perequationsCount = runInNewTx(() -> importPerequations(root, compteIdMap));
        runInNewTx(() -> {
            // Nettoyage complet des péréquations/intérêts automatiques après import
            // (fait 1 seule fois pour forcer un recalcul sain au prochain affichage)
            final long deletedAuto = perequationRepository.delete("isAutomatique = true");
            em.flush();
            em.clear();
            LOGGER.log(Level.INFO, "Péréquations automatiques purgées après import : {0}",
                    deletedAuto);
        });
        runInNewTx(() -> restartSequenceToMaxPlusOne("PEREQUATIONENTITY_SEQ",
                PerequationEntity.class));

        return new ImportReport(naturesCount, comptesCount, tauxCount, operationsCount,
                perequationsCount);
    }

    private void deleteTableAndCommit(final Class<?> entityClass) {
        final String tableName = entityClass.getSimpleName();
        em.createQuery("DELETE FROM " + tableName).asStatement().execute();
        em.flush();
        em.clear();
    }

    private int importNatures(final JsonNode root, final Map<Long, Long> natureIdMap) {
        final Map<String, Long> libelleToId = new HashMap<>();
        final Map<Long, String> idToLibelle = new HashMap<>();

        // Charge les natures déjà présentes (notamment les 4 natures de base si non purgées)
        for (final NatureEntity existing : em.createQuery("SELECT e FROM NatureEntity e",
                NatureEntity.class).getResultList()) {
            idToLibelle.put(existing.getId(), existing.getLibelle());
            if (existing.getLibelle() != null) {
                libelleToId.putIfAbsent(
                        existing.getLibelle().trim().toLowerCase(Locale.ROOT),
                        existing.getId());
            }
        }

        // Garantit que les 4 natures de base (1..4) existent sans jamais les réinsérer
        ensureBaseNature(ConfigurationFinancesService.ID_SOLDE_OPERATION,
                "SOLDE DE DEBUT DE MOIS", natureIdMap, libelleToId, idToLibelle);
        ensureBaseNature(ConfigurationFinancesService.ID_PEREQUATION_OPERATION,
                "PEREQUATION", natureIdMap, libelleToId, idToLibelle);
        ensureBaseNature(ConfigurationFinancesService.ID_INTERETS_OPERATION,
                "INTERETS", natureIdMap, libelleToId, idToLibelle);
        ensureBaseNature(ConfigurationFinancesService.ID_VIREMENT_OPERATION,
                "VIREMENT", natureIdMap, libelleToId, idToLibelle);
        em.flush();

        // Recale NATUREENTITY_SEQ au-delà des 4 natures de base (MAX(id) + 1)
        // avant d'appeler em.persist(...) afin d'éviter toute collision sur les IDs 1..4.
        restartSequenceToMaxPlusOne("NATUREENTITY_SEQ", NatureEntity.class);

        int naturesCount = 0;
        final JsonNode naturesNode = root.path("natures");
        if (naturesNode.isArray()) {
            for (final JsonNode n : naturesNode) {
                final long oldId = n.path("id").asLong();
                final String libelle = n.path("libelle").asString("").trim();
                final String key = libelle.toLowerCase(Locale.ROOT);

                // Ne jamais réinsérer les 4 natures de base (par id 1..4 ou par libellé de base)
                if (oldId >= 1L && oldId <= 4L) {
                    natureIdMap.put(oldId, natureIdMap.getOrDefault(oldId, oldId));
                    continue;
                }
                if (isBaseNatureLabel(key)) {
                    final Long baseId = libelleToId.get(key);
                    if (baseId != null) {
                        natureIdMap.put(oldId, baseId);
                    }
                    continue;
                }

                final Long existingId = libelleToId.get(key);
                if (existingId != null) {
                    natureIdMap.put(oldId, existingId);
                    continue;
                }

                final NatureEntity entity = new NatureEntity();
                entity.setLibelle(libelle);
                em.persist(entity);
                em.flush();
                libelleToId.put(key, entity.getId());
                natureIdMap.put(oldId, entity.getId());
                naturesCount++;
            }
        }
        em.flush();
        em.clear();
        return naturesCount;
    }

    private boolean isBaseNatureLabel(final String lowerKey) {
        return "solde de debut de mois".equals(lowerKey)
                || "solde initial".equals(lowerKey)
                || "perequation".equals(lowerKey)
                || "péréquation".equals(lowerKey)
                || "interets".equals(lowerKey)
                || "intérêts".equals(lowerKey)
                || "virement".equals(lowerKey);
    }

    private void ensureBaseNature(final long baseId, final String defaultLabel,
                                  final Map<Long, Long> natureIdMap,
                                  final Map<String, Long> libelleToId,
                                  final Map<Long, String> idToLibelle) {
        if (idToLibelle.containsKey(baseId)) {
            natureIdMap.put(baseId, baseId);
            final String existingLabel = idToLibelle.get(baseId);
            if (existingLabel != null) {
                libelleToId.putIfAbsent(existingLabel.trim().toLowerCase(Locale.ROOT), baseId);
            }
            return;
        }
        final Long existingByLabel = libelleToId.get(defaultLabel.toLowerCase(Locale.ROOT));
        if (existingByLabel != null) {
            natureIdMap.put(baseId, existingByLabel);
            return;
        }
        em.createNativeQuery("MERGE INTO NatureEntity (id, libelle) KEY(id) VALUES (?1, ?2)")
                .setParameter(1, baseId)
                .setParameter(2, defaultLabel)
                .asStatement().execute();
        natureIdMap.put(baseId, baseId);
        libelleToId.putIfAbsent(defaultLabel.toLowerCase(Locale.ROOT), baseId);
        idToLibelle.put(baseId, defaultLabel);
    }

    private int importComptes(final JsonNode root, final Map<Long, Long> compteIdMap) {
        int comptesCount = 0;
        final JsonNode comptesNode = root.path("comptes");
        if (comptesNode.isArray()) {
            for (final JsonNode c : comptesNode) {
                final long oldId = c.path("id").asLong();
                final CompteEntity entity = new CompteEntity();
                entity.setNom(c.path("nom").asString(""));
                entity.setBalanceInitial(parseDecimal(c.get("balanceInitial"), BigDecimal.ZERO));
                entity.setDateDebut(parseDate(c.get("dateDebut")));
                entity.setType(parseEnum(c.get("type"), TypeCompte.values(), TypeCompte.COURANT));
                em.persist(entity);
                em.flush();
                compteIdMap.put(oldId, entity.getId());
                comptesCount++;
            }
        }
        em.flush();
        em.clear();
        return comptesCount;
    }

    private int importTaux(final JsonNode root, final Map<Long, Long> compteIdMap) {
        int tauxCount = 0;
        final JsonNode tauxNode = root.path("taux");
        if (tauxNode.isArray()) {
            for (final JsonNode t : tauxNode) {
                final long oldCompteId = t.path("idCompte").asLong(t.path("idcompte").asLong());
                final Long mappedCompteId = compteIdMap.get(oldCompteId);
                if (mappedCompteId == null) {
                    continue;
                }
                final TauxEntity entity = new TauxEntity();
                entity.setIdCompte(mappedCompteId);
                entity.setDateTaux(parseDate(t.get("dateTaux")));
                entity.setTaux(parseDecimal(t.get("taux"), BigDecimal.ZERO));
                em.persist(entity);
                tauxCount++;
            }
        }
        em.flush();
        em.clear();
        return tauxCount;
    }

    private int importOperations(final JsonNode root, final Map<Long, Long> compteIdMap,
                                 final Map<Long, Long> natureIdMap) {
        int operationsCount = 0;
        final JsonNode opsNode = root.path("operations");
        if (opsNode.isArray()) {
            for (final JsonNode o : opsNode) {
                final Long mappedCompteId = compteIdMap.get(o.path("idCompte").asLong());
                if (mappedCompteId == null) {
                    continue;
                }
                final Long mappedNatureId = natureIdMap.get(o.path("idNature").asLong());
                if (mappedNatureId == null) {
                    continue;
                }
                final OperationEntity entity = new OperationEntity();
                entity.setIdCompte(mappedCompteId);
                entity.setIdNature(mappedNatureId);
                entity.setLabel(o.path("label").asString(""));
                entity.setMontant(parseDecimal(o.get("montant"), BigDecimal.ZERO));
                entity.setTypeTransaction(
                        parseEnum(o.get("typeTransaction"), TypeTransaction.values(),
                                TypeTransaction.DEPENSE));
                entity.setTypeFrequence(parseEnum(o.get("typeFrequence"), TypeFrequence.values(),
                        TypeFrequence.UNIQUE));
                entity.setFrequence(o.path("frequence").asInt(1));
                entity.setDebut(parseDate(o.get("debut")));
                entity.setFin(parseDate(o.get("fin")));
                entity.setVirement(parseUuid(o.get("virement")));
                em.persist(entity);
                operationsCount++;
            }
        }
        em.flush();
        em.clear();
        return operationsCount;
    }

    private int importPerequations(final JsonNode root, final Map<Long, Long> compteIdMap) {
        int perequationsCount = 0;
        final JsonNode perNode = root.path("perequations");
        if (perNode.isArray()) {
            for (final JsonNode p : perNode) {
                // Ignore les péréquations/intérêts automatiques à l'import
                if (p.path("isAutomatique").asBoolean(false)) {
                    continue;
                }
                final Long mappedCompteId = compteIdMap.get(p.path("idCompte").asLong());
                if (mappedCompteId == null) {
                    continue;
                }
                final PerequationEntity entity = new PerequationEntity();
                entity.setIdCompte(mappedCompteId);
                entity.setDate(parseDate(p.get("date")));
                entity.setMontantReel(parseDecimal(p.get("montantReel"), BigDecimal.ZERO));
                entity.setLibelle(p.path("libelle").asString(""));
                entity.setType(parseEnum(p.get("type"), TypeTransaction.values(),
                        TypeTransaction.PEREQUATION));
                entity.setAutomatique(false);
                em.persist(entity);
                perequationsCount++;
            }
        }
        em.flush();
        em.clear();
        return perequationsCount;
    }

    private void runInNewTx(final Runnable action) {
        QuarkusTransaction.requiringNew().run(action);
    }

    private <T> T runInNewTx(final java.util.function.Supplier<T> supplier) {
        return QuarkusTransaction.requiringNew().call(supplier::get);
    }

    private void restartSequenceAt(final String sequenceName, final long value) {
        final String sql = "ALTER SEQUENCE " + sequenceName + " RESTART WITH " + value;
        em.createNativeQuery(sql).asStatement().execute();
        LOGGER.log(Level.INFO, "Séquence {0} réinitialisée à {1}",
                new Object[]{sequenceName, value});
    }

    private void restartSequenceToMaxPlusOne(final String sequenceName,
                                             final Class<?> entityClass) {
        final String tableName = entityClass.getSimpleName();
        final Number maxObj =
                em.createQuery("SELECT COALESCE(MAX(e.id), 0L) FROM " + tableName + " e",
                        Number.class).getSingleResultOrNull();
        final long maxId = (maxObj != null) ? maxObj.longValue() : 0L;
        final long nextVal = maxId + 1L;
        restartSequenceAt(sequenceName, nextVal);
        LOGGER.log(Level.INFO, "Séquence {0} recalée à {1} (MAX(id)={2})",
                new Object[]{sequenceName, nextVal, maxId});
    }

    public record ImportReport(int naturesImported, int comptesImported, int tauxImported,
                               int operationsImported, int perequationsImported) {
        public String formatResume() {
            return naturesImported + " natures, " + comptesImported + " comptes, " + tauxImported +
                    " taux, " + operationsImported + " opérations, " + perequationsImported +
                    " péréquations";
        }
    }
}
