package org.famille.finances.backend.nature;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;

@Entity
public class NatureEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "nature_seq")
    @SequenceGenerator(name = "nature_seq", sequenceName = "NatureEntity_SEQ", allocationSize = 1)
    long id;
    @Column(nullable = false)
    String libelle;

    public long getId() {
        return id;
    }

    public NatureEntity setId(final long id) {
        this.id = id;
        return this;
    }

    public String getLibelle() {
        return libelle;
    }

    public NatureEntity setLibelle(final String libelle) {
        this.libelle = libelle;
        return this;
    }
}
