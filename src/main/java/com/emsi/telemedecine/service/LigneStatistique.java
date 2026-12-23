package com.emsi.telemedecine.service;

/** Nombre de patients différents et de rendez-vous pour une période (jour, mois ou total). */
public record LigneStatistique(String periode, long patients, long rendezVous) {
}
