package com.emsi.telemedecine.exception;

/** L'action n'est pas permise sur ce rendez-vous ou ce créneau. */
public class OperationInterditeException extends TelemedecineException {

    public OperationInterditeException(String message) {
        super(message);
    }
}
