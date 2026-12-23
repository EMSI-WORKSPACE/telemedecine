package com.emsi.telemedecine.service;

/** Valeurs modifiables du profil patient (date au format jj/mm/aaaa). */
public record ModificationProfil(String nom, String prenom, String telephone,
                                 String dateNaissance, String adresse) {
}
