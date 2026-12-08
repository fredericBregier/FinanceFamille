
    create sequence CompteEntity_SEQ start with 1 increment by 50;

    create sequence NatureEntity_SEQ start with 1 increment by 50;

    create sequence OperationEntity_SEQ start with 1 increment by 50;

    create sequence PerequationEntity_SEQ start with 1 increment by 50;

    create sequence TauxEntity_SEQ start with 1 increment by 50;

    create table CompteEntity (
        balanceInitial numeric(38,2) not null,
        dateDebut date not null,
        type tinyint not null check ((type between 0 and 3)),
        id bigint not null,
        nom varchar(255),
        primary key (id)
    );

    create table NatureEntity (
        id bigint not null,
        libelle varchar(255) not null,
        primary key (id)
    );

    create table OperationEntity (
        debut date,
        fin date,
        frequence integer not null,
        montant numeric(38,2) not null,
        typeFrequence tinyint not null check ((typeFrequence between 0 and 3)),
        typeTransaction tinyint not null check ((typeTransaction between 0 and 3)),
        id bigint not null,
        idcompte BIGINT REFERENCES CompteEntity(id) ON DELETE CASCADE not null,
        idnature BIGINT REFERENCES NatureEntity(id) ON DELETE CASCADE not null,
        label varchar(255),
        primary key (id)
    );

    create table PerequationEntity (
        date date not null,
        isAutomatique boolean not null,
        montantReel numeric(38,2) not null,
        type tinyint not null check ((type between 0 and 3)),
        id bigint not null,
        idcompte BIGINT REFERENCES CompteEntity(id) ON DELETE CASCADE not null,
        libelle varchar(255),
        primary key (id)
    );

    create table TauxEntity (
        dateTaux date not null,
        taux numeric(38,2) not null,
        id bigint not null,
        idcompte BIGINT REFERENCES CompteEntity(id) ON DELETE CASCADE not null,
        primary key (id)
    );
insert into natureentity (id, libelle) values (1, 'SOLDE DE DEBUT DE MOIS');
insert into natureentity (id, libelle) values (2, 'PEREQUATION');
insert into natureentity (id, libelle) values (3, 'INTERETS');
alter sequence natureentity_seq restart with 4;
