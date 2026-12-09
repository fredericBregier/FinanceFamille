
    ALTER TABLE OperationEntity ADD COLUMN virement UUID;

    create index idx_operations_virement
       on OperationEntity (virement);

-- 1. Déplace la ligne 4 (si elle existe)
--    INSERT INTO NatureEntity (libelle)
--        SELECT libele FROM NatureEntity WHERE id = 4;
-- 2. Met à jour les tables qui la référence
--    UPDATE OperationEntity SET idnature =
--        (SELECT MAX(id) FROM NatureEntity) WHERE idnature = 4;
-- 3. Met à jour la Nature 4 à VIREMENT
--    UPDATE NatureEntity SET libelle = 'VIREMENT' WHERE id = 4;

