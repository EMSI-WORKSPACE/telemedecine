package com.emsi.telemedecine.exception;

/** Une valeur saisie est absente ou incorrecte. */
public class DonneesInvalidesException extends TelemedecineException {

    public DonneesInvalidesException(String message) {
        super(message);
    }
}
