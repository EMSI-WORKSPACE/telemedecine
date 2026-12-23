package com.emsi.telemedecine.service;

/** Ligne affichée dans le résultat de la recherche de médecins. */
public record MedecinResultat(Long id, String nom, String prenom, String specialite,
                              int anneesExperience, String description) {
}
