package com.emsi.telemedecine.exception;

/** Un compte existe déjà avec cet email. */
public class EmailDejaUtiliseException extends TelemedecineException {

    public EmailDejaUtiliseException(String email) {
        super("Un compte existe déjà avec l'email : " + email);
    }
}
