package com.emsi.telemedecine.exception;

/** Le créneau est déjà réservé, passé ou en conflit avec un autre. */
public class CreneauIndisponibleException extends TelemedecineException {

    public CreneauIndisponibleException(String message) {
        super(message);
    }
}
