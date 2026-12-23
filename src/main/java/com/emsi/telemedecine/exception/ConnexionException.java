package com.emsi.telemedecine.exception;

/** Connexion refusée ou aucun utilisateur connecté. */
public class ConnexionException extends TelemedecineException {

    public ConnexionException(String message) {
        super(message);
    }
}
