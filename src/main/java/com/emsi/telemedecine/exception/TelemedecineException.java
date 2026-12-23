package com.emsi.telemedecine.exception;

/** Erreur métier dont le message peut être affiché à l'utilisateur. */
public class TelemedecineException extends RuntimeException {

    public TelemedecineException(String message) {
        super(message);
    }
}
