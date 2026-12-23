package com.emsi.telemedecine.service;

import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.helper.DateHelper;

import java.time.LocalDate;
import java.time.LocalTime;

/** Rendez-vous affiché dans les écrans du patient et du médecin. */
public record RendezVousResultat(Long id, Long medecinId, String medecin, String patient,
                                 LocalDate date, LocalTime heure, String motif, String description,
                                 StatutRendezVous statut) {

    // Ces méthodes servent à activer les boutons ; les services refont tous les contrôles

    public boolean modifiable() {
        return (statut == StatutRendezVous.EN_ATTENTE || statut == StatutRendezVous.CONFIRME)
                && DateHelper.isFuture(date, heure);
    }

    public boolean presencePossible() {
        return statut == StatutRendezVous.CONFIRME && date.equals(LocalDate.now());
    }

    public boolean refusable() {
        return statut == StatutRendezVous.EN_ATTENTE;
    }

    public boolean acceptable() {
        return refusable() && !date.isBefore(LocalDate.now());
    }
}
