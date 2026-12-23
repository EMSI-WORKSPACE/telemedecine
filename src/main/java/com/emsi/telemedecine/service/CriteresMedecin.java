package com.emsi.telemedecine.service;

import com.emsi.telemedecine.enums.TriMedecin;

/** Filtres et tri de la recherche. Un nom vide ou une spécialité null = pas de filtre. */
public record CriteresMedecin(String nom, String specialite, int experienceMinimale,
                              TriMedecin tri, boolean croissant) {
}
