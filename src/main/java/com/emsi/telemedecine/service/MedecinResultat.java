package com.emsi.telemedecine.service;

/** Médecin affiché dans la recherche et la réservation. */
public record MedecinResultat(Long id, String nom, String prenom, String specialite,
                              int anneesExperience, String description) {

    // Texte affiché dans les listes déroulantes
    @Override
    public String toString() {
        return nom + " " + prenom + " (" + specialite + ")";
    }
}
