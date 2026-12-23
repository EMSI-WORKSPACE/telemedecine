package com.emsi.telemedecine.service;

/** Valeurs saisies dans le formulaire d'inscription (date au format jj/mm/aaaa). */
public record InscriptionPatient(String nom, String prenom, String email, String telephone,
                                 String dateNaissance, String adresse,
                                 String motDePasse, String confirmation) {
}
