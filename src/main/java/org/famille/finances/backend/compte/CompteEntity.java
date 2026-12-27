package org.famille.finances.backend.compte;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import org.famille.finances.metier.dto.TypeCompte;
import org.famille.finances.metier.outils.GestionEuros;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class CompteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "compte_seq")
    @SequenceGenerator(name = "compte_seq", sequenceName = "CompteEntity_SEQ", allocationSize = 1)
    long id;
    String nom;
    @Column(nullable = false)
    BigDecimal balanceInitial;
    @Column(nullable = false)
    LocalDate dateDebut;
    @Column(nullable = false)
    TypeCompte type;

    public long getId() {
        return id;
    }

    public CompteEntity setId(final long id) {
        this.id = id;
        return this;
    }

    public String getNom() {
        return nom;
    }

    public CompteEntity setNom(final String nom) {
        this.nom = nom;
        return this;
    }

    public BigDecimal getBalanceInitial() {
        return balanceInitial;
    }

    public CompteEntity setBalanceInitial(final BigDecimal balanceInitial) {
        this.balanceInitial = GestionEuros.arrondirEuros(balanceInitial);
        return this;
    }

    public TypeCompte getType() {
        return type;
    }

    public CompteEntity setType(final TypeCompte type) {
        this.type = type;
        return this;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public CompteEntity setDateDebut(final LocalDate dateDebut) {
        this.dateDebut = dateDebut;
        return this;
    }
}
