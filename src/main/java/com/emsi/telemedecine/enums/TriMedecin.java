package com.emsi.telemedecine.enums;

/** Critères de tri de la recherche de médecins. */
public enum TriMedecin {
    NOM("Nom"),
    SPECIALITE("Spécialité"),
    EXPERIENCE("Expérience");

    private final String libelle;

    TriMedecin(String libelle) {
        this.libelle = libelle;
    }

    // Texte affiché dans la liste déroulante
    @Override
    public String toString() {
        return libelle;
    }
}
