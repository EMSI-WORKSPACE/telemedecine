package com.emsi.telemedecine.service;

import java.time.LocalTime;

/** Place d'un patient dans la salle d'attente d'un médecin. */
public record PlaceAttente(int position, Long rendezVousId, String patient, String medecin,
                           LocalTime heure, String motif) {
}
