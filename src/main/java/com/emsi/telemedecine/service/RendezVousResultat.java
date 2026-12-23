package com.emsi.telemedecine.service;

import com.emsi.telemedecine.enums.StatutRendezVous;

import java.time.LocalDate;
import java.time.LocalTime;

/** Rendez-vous affiché dans les écrans du patient et du médecin. */
public record RendezVousResultat(Long id, Long medecinId, String medecin, String patient,
                                 LocalDate date, LocalTime heure, String motif, String description,
                                 StatutRendezVous statut) {
}
