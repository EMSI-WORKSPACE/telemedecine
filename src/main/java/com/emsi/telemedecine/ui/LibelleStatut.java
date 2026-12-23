package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.enums.StatutRendezVous;

/** Texte lisible des statuts, sans modifier l'enum partagé. */
final class LibelleStatut {

    private LibelleStatut() {
    }

    static String de(StatutRendezVous statut) {
        return switch (statut) {
            case EN_ATTENTE -> "En attente";
            case CONFIRME -> "Confirmé";
            case REFUSE -> "Refusé";
            case ANNULE -> "Annulé";
            case EN_COURS -> "En cours";
            case TERMINE -> "Terminé";
        };
    }
}
