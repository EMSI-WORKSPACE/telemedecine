package com.emsi.telemedecine.service;

import com.emsi.telemedecine.helper.DateHelper;

import java.time.LocalDate;
import java.time.LocalTime;

/** Créneau d'un médecin affiché dans les écrans. */
public record Creneau(Long id, LocalDate date, LocalTime debut, LocalTime fin, boolean libre, boolean reserve) {

    public String etat() {
        if (libre) {
            return "Libre";
        }
        return reserve ? "Réservé" : "Passé";
    }

    // Texte affiché dans les listes déroulantes
    @Override
    public String toString() {
        return DateHelper.format(date) + " de " + DateHelper.format(debut) + " à " + DateHelper.format(fin);
    }
}
