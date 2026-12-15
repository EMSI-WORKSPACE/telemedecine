package com.emsi.telemedecine.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ordonnance")
public class Ordonnance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "consultation_id", nullable = false, unique = true)
    private Consultation consultation;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation = LocalDate.now();

    @Column(name = "recommandations", length = 2000)
    private String recommandations;

    @OneToMany(mappedBy = "ordonnance", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneOrdonnance> lignes = new ArrayList<>();

    public Ordonnance() {
    }

    public Ordonnance(Long id, Consultation consultation, LocalDate dateCreation, String recommandations) {
        this.id = id;
        this.consultation = consultation;
        this.dateCreation = dateCreation;
        this.recommandations = recommandations;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Consultation getConsultation() {
        return consultation;
    }

    public void setConsultation(Consultation consultation) {
        this.consultation = consultation;
    }

    public LocalDate getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDate dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getRecommandations() {
        return recommandations;
    }

    public void setRecommandations(String recommandations) {
        this.recommandations = recommandations;
    }

    public List<LigneOrdonnance> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneOrdonnance> lignes) {
        this.lignes = lignes;
    }
}