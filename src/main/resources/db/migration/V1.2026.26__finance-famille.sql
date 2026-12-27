-- V4 : Alignement des séquences Hibernate/H2 sur increment by 1 pour éviter les collisions après import

ALTER SEQUENCE CompteEntity_SEQ INCREMENT BY 1;
ALTER SEQUENCE NatureEntity_SEQ INCREMENT BY 1;
ALTER SEQUENCE OperationEntity_SEQ INCREMENT BY 1;
ALTER SEQUENCE PerequationEntity_SEQ INCREMENT BY 1;
ALTER SEQUENCE TauxEntity_SEQ INCREMENT BY 1;

