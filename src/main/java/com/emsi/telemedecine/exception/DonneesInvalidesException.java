package com.emsi.telemedecine.exception;

import com.emsi.telemedecine.enums.ChampPatient;

/** Une valeur saisie est absente ou incorrecte. */
public class DonneesInvalidesException extends TelemedecineException {

    private final ChampPatient champ;

    public DonneesInvalidesException(String message) {
        this(message, null);
    }

    public DonneesInvalidesException(String message, ChampPatient champ) {
        super(message);
        this.champ = champ;
    }

    /** Champ en erreur, ou null s'il n'est pas précisé. */
    public ChampPatient getChamp() {
        return champ;
    }
}
