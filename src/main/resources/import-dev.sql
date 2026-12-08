-- This file allow to write SQL commands that will be emitted in test and dev.
-- The commands are commented as their support depends of the database
-- insert into natureentity (id, libelle)
-- values (-1, 'SOLDE DE DEBUT DE MOIS');
-- insert into natureentity (id, libelle)
-- values (0, 'AJUSTEMENT');
-- insert into natureentity (id, libelle)
-- values (1, 'INTERETS');
insert IGNORE into natureentity (id, libelle)
values (4, 'SALAIRE');
insert IGNORE into natureentity (id, libelle)
values (5, 'NOURRITURE');
insert IGNORE into natureentity (id, libelle)
values (6, 'LOGEMENT');
insert IGNORE into natureentity (id, libelle)
values (7, 'ABONNEMENT');
alter sequence natureentity_seq restart with 10;

insert IGNORE into compteentity (id, nom, balanceInitial, type, dateDebut)
values (1, 'CCP FB', 12.5, 0, dateadd('MONTH', -5, current_date()));
insert IGNORE into compteentity (id, nom, balanceInitial, type, dateDebut)
values (2, 'CC VB', 120.5, 0, dateadd('MONTH', -5, current_date()));
insert IGNORE into compteentity (id, nom, balanceInitial, type, dateDebut)
values (3, 'LA FB', 1255.5, 1, dateadd('MONTH', -5, current_date()));
alter sequence compteentity_seq restart with 4;

insert IGNORE into tauxentity (id, idCompte, dateTaux, taux)
values (1, 3, dateadd('MONTH', -5, current_date()), 3.5);
alter sequence tauxentity_seq restart with 4;

insert IGNORE into operationentity (id, idCompte, idNature, label, montant, typetransaction,
                             typefrequence, frequence, debut, fin)
values ( 1, 1, 4, 'Salaire', 2500.0, 1, 2, 1, dateadd('MONTH', -5, current_date())
       , dateadd('MONTH', 6, current_date()));
insert IGNORE into operationentity (id, idCompte, idNature, label, montant, typetransaction,
                             typefrequence, frequence, debut, fin)
values ( 2, 1, 5, 'Courses', 75.4, 2, 0, 1, dateadd('DAY', 5, current_date())
       , dateadd('DAY', -5, current_date()));
insert IGNORE into operationentity (id, idCompte, idNature, label, montant, typetransaction,
                             typefrequence, frequence, debut, fin)
values ( 3, 1, 6, 'Electricité', 62.0, 2, 2, 1, dateadd('MONTH', -5, current_date())
       , null);
insert IGNORE into operationentity (id, idCompte, idNature, label, montant, typetransaction,
                             typefrequence, frequence, debut, fin)
values ( 4, 1, 7, 'Facture Internet', 39.99, 2, 2, 1, dateadd('MONTH', -5,
                                                               current_date())
       , dateadd('MONTH', 6, current_date()));
alter sequence operationentity_seq restart with 10;
