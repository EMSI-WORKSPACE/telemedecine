package com.emsi.telemedecine.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "ligne_ordonnance")
public class LigneOrdonnance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ordonnance_id", nullable = false)
    private Ordonnance ordonnance;

    @Column(name = "nom_medicament", nullable = false, length = 150)
    private String nomMedicament;

    @Column(name = "dosage", length = 100)
    private String dosage;

    @Column(name = "posologie", length = 255)
    private String posologie;

    @Column(name = "duree_jours")
    private Integer dureeJours;

    public LigneOrdonnance() {
    }

    public LigneOrdonnance(Long id, Ordonnance ordonnance, String nomMedicament, String dosage, String posologie, Integer dureeJours) {
        this.id = id;
        this.ordonnance = ordonnance;
        this.nomMedicament = nomMedicament;
        this.dosage = dosage;
        this.posologie = posologie;
        this.dureeJours = dureeJours;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Ordonnance getOrdonnance() {
        return ordonnance;
    }

    public void setOrdonnance(Ordonnance ordonnance) {
        this.ordonnance = ordonnance;
    }

    public String getNomMedicament() {
        return nomMedicament;
    }

    public void setNomMedicament(String nomMedicament) {
        this.nomMedicament = nomMedicament;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getPosologie() {
        return posologie;
    }

    public void setPosologie(String posologie) {
        this.posologie = posologie;
    }

    public Integer getDureeJours() {
        return dureeJours;
    }

    public void setDureeJours(Integer dureeJours) {
        this.dureeJours = dureeJours;
    }
}