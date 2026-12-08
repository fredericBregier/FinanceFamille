
    create index idx_operations_idcompte_debut 
       on OperationEntity (idcompte, debut);

    create index idx_operations_idnature_debut 
       on OperationEntity (idnature, debut);

    create index idx_perequations_idcompte_type_date 
       on PerequationEntity (idcompte, type, date);

    create index idx_taux_idcompte_date 
       on TauxEntity (idcompte, dateTaux);
