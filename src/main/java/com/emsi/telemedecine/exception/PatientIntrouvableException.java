package com.emsi.telemedecine.exception;

/** Aucun patient ne correspond à l'identifiant demandé. */
public class PatientIntrouvableException extends TelemedecineException {

    public PatientIntrouvableException(Long id) {
        super("Patient introuvable (id " + id + ").");
    }
}
