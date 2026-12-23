package com.emsi.telemedecine.enums;

/** Champs des formulaires patient, pour indiquer lequel contient une erreur. */
public enum ChampPatient {
    NOM("Le nom"),
    PRENOM("Le prénom"),
    EMAIL("L'email"),
    TELEPHONE("Le téléphone"),
    DATE_NAISSANCE("La date de naissance"),
    ADRESSE("L'adresse"),
    MOT_DE_PASSE("Le mot de passe"),
    CONFIRMATION("La confirmation");

    private final String libelle;

    ChampPatient(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
