package com.emsi.telemedecine.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "compte_rendu")
public class CompteRendu {

    @Column(name = "diagnostic", length = 2000)
    private String diagnostic;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "consultation_id", nullable = false, unique = true)
    private Consultation consultation;

    @Column(name = "observations", length = 4000)
    private String observations;

    @Column(name = "recommandations", length = 2000)
    private String recommandations;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation = LocalDate.now();

    public CompteRendu() {
    }

    public CompteRendu(Long id, Consultation consultation, String observations, String recommandations, LocalDate dateCreation) {
        this.id = id;
        this.consultation = consultation;
        this.observations = observations;
        this.recommandations = recommandations;
        this.dateCreation = dateCreation;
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

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public String getRecommandations() {
        return recommandations;
    }

    public void setRecommandations(String recommandations) {
        this.recommandations = recommandations;
    }

    public LocalDate getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDate dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getDiagnostic() { return diagnostic; }
    public void setDiagnostic(String diagnostic) { this.diagnostic = diagnostic; }
}
