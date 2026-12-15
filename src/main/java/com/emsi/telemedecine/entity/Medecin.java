package com.emsi.telemedecine.entity;

import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.enums.StatutMedecin;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "medecin")
public class Medecin extends User {

    @Column(name = "numero_ordre", length = 50, nullable = false, unique = true)
    private String numeroOrdre;

    @Column(length = 1000)
    private String description;

    @Column(name = "annees_experience", nullable = false)
    private int anneesExperience;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", length = 20, nullable = false)
    private StatutMedecin statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "specialite_id", nullable = false)
    private Specialite specialite;

    protected Medecin() {
        super();
    }

    public Medecin(String nom, String prenom, String email,
                   String telephone, String motDePasse,
                   String numeroOrdre, String description,
                   int anneesExperience, StatutMedecin statut,
                   Specialite specialite) {
        super(nom, prenom, email, telephone, motDePasse, Role.MEDECIN);
        this.numeroOrdre = numeroOrdre;
        this.description = description;
        this.anneesExperience = anneesExperience;
        this.statut = statut;
        this.specialite = specialite;
    }

    public String getNumeroOrdre() {
        return numeroOrdre;
    }

    public void setNumeroOrdre(String numeroOrdre) {
        this.numeroOrdre = numeroOrdre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getAnneesExperience() {
        return anneesExperience;
    }

    public void setAnneesExperience(int anneesExperience) {
        this.anneesExperience = anneesExperience;
    }

    public StatutMedecin getStatut() {
        return statut;
    }

    public void setStatut(StatutMedecin statut) {
        this.statut = statut;
    }

    public Specialite getSpecialite() {
        return specialite;
    }

    public void setSpecialite(Specialite specialite) {
        this.specialite = specialite;
    }
}