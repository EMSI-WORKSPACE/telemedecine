package com.emsi.telemedecine.entity;

import com.emsi.telemedecine.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "patient")
public class Patient extends User {

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Column(length = 255)
    private String adresse;

    protected Patient() {
        super();
    }

    public Patient(String nom, String prenom, String email,
                   String telephone, String motDePasse,
                   LocalDate dateNaissance, String adresse) {
        super(nom, prenom, email, telephone, motDePasse, Role.PATIENT);
        this.dateNaissance = dateNaissance;
        this.adresse = adresse;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }
}