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
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@ApplicationScoped
public class ImportJsonService {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final EntityManager em;

    public ImportJsonService(final EntityManager em) {
        this.em = Objects.requireNonNull(em, "em ne doit pas être null");
    }

    @ActivateRequestContext
    @Transactional
    public ImportReport importFromFile(final Path sourceFile, final boolean replaceExisting) throws
            IOException {
        Objects.requireNonNull(sourceFile, "sourceFile ne doit pas être null");
        final String json = Files.readString(sourceFile, StandardCharsets.UTF_8);
        return importFromJson(json, replaceExisting);
    }

    @ActivateRequestContext
    @Transactional
    public ImportReport importFromJson(final String jsonContent, final boolean replaceExisting) {
        Objects.requireNonNull(jsonContent, "jsonContent ne doit pas être null");
        final JsonNode root = MAPPER.readTree(jsonContent);

        if (replaceExisting) {
            deleteAll(PerequationEntity.class);
            deleteAll(OperationEntity.class);
            deleteAll(TauxEntity.class);
            deleteAll(CompteEntity.class);
            deleteAll(NatureEntity.class);
            em.flush();
        }

        final Map<Long, Long> natureIdMap = new HashMap<>();
        final Map<Long, Long> compteIdMap = new HashMap<>();

        // Garantit le mapping des 4 natures techniques (1..4)
        final Map<String, Long> libelleToId = new HashMap<>();
        for (final NatureEntity existing : em.createQuery("SELECT e FROM NatureEntity e",
                NatureEntity.class).getResultList()) {
            if (existing.getLibelle() != null) {
                libelleToId.putIfAbsent(
                        existing.getLibelle().trim().toLowerCase(java.util.Locale.ROOT),
                        existing.getId());
            }
        }
        natureIdMap.put(ConfigurationFinancesService.ID_SOLDE_OPERATION,
                ConfigurationFinancesService.ID_SOLDE_OPERATION);
        natureIdMap.put(ConfigurationFinancesService.ID_PEREQUATION_OPERATION,
                ConfigurationFinancesService.ID_PEREQUATION_OPERATION);
        natureIdMap.put(ConfigurationFinancesService.ID_INTERETS_OPERATION,
                ConfigurationFinancesService.ID_INTERETS_OPERATION);
        natureIdMap.put(ConfigurationFinancesService.ID_VIREMENT_OPERATION,
                ConfigurationFinancesService.ID_VIREMENT_OPERATION);

        int naturesCount = 0;
        final JsonNode naturesNode = root.path("natures");
        if (naturesNode.isArray()) {
            for (final JsonNode n : naturesNode) {
                final long oldId = n.path("id").asLong();
                final String libelle = n.path("libelle").asString("").trim();
                final String key = libelle.toLowerCase(java.util.Locale.ROOT);

                if (oldId >= 1L && oldId <= 4L) {
                    natureIdMap.put(oldId, oldId);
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

        int tauxCount = 0;
        final JsonNode tauxNode = root.path("taux");
        if (tauxNode.isArray()) {
            for (final JsonNode t : tauxNode) {
                final Long mappedCompteId = compteIdMap.get(t.path("idCompte").asLong());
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

        int perequationsCount = 0;
        final JsonNode perNode = root.path("perequations");
        if (perNode.isArray()) {
            for (final JsonNode p : perNode) {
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
                entity.setAutomatique(p.path("isAutomatique").asBoolean(false));
                em.persist(entity);
                perequationsCount++;
            }
        }

        // Resynchronise les séquences H2 / Hibernate après import pour éviter les collisions
        // d'ID (ex: NATUREENTITY_SEQ)
        syncSequenceIfExists("NATUREENTITY_SEQ", NatureEntity.class);
        syncSequenceIfExists("COMPTEENTITY_SEQ", CompteEntity.class);
        syncSequenceIfExists("TAUXENTITY_SEQ", TauxEntity.class);
        syncSequenceIfExists("OPERATIONENTITY_SEQ", OperationEntity.class);
        syncSequenceIfExists("PEREQUATIONENTITY_SEQ", PerequationEntity.class);

        return new ImportReport(naturesCount, comptesCount, tauxCount, operationsCount,
                perequationsCount);
    }

    private <T> void deleteAll(final Class<T> entityClass) {
        final var entities =
                em.createQuery("SELECT e FROM " + entityClass.getSimpleName() + " e", entityClass)
                        .getResultList();
        for (final T entity : entities) {
            em.remove(entity);
        }
    }

    private static BigDecimal parseDecimal(final JsonNode node, final BigDecimal fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        final String text = node.asString("").trim();
        return text.isEmpty() ? fallback : new BigDecimal(text);
    }

    private static LocalDate parseDate(final JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        final String text = node.asString("").trim();
        return text.isEmpty() ? null : LocalDate.parse(text);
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
        return text.isEmpty() ? null : UUID.fromString(text);
    }

    private void syncSequenceIfExists(final String sequenceName, final Class<?> entityClass) {
        final String tableName = entityClass.getSimpleName();
        final Number maxObj =
                em.createQuery("SELECT COALESCE(MAX(e.id), 0L) FROM " + tableName + " e",
                        Number.class).getSingleResultOrNull();
        final long maxId = (maxObj != null) ? maxObj.longValue() : 0L;
        final long nextVal = maxId + 1L;
        try {
            em.createNativeQuery("ALTER SEQUENCE " + sequenceName + " RESTART WITH " + nextVal)
                    .asStatement().execute();
        } catch (final RuntimeException _) {
            // Séquence absente ou nom différent selon le dialecte H2
        }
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