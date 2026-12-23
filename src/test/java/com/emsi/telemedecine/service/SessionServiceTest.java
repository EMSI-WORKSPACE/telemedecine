package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.exception.ConnexionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SessionServiceTest {

    private final SessionService sessionService = new SessionService();

    @Test
    void connexionPuisDeconnexion() {
        Patient patient = mock(Patient.class);
        sessionService.connecter(patient);
        assertSame(patient, sessionService.getUtilisateur());

        sessionService.deconnecter();
        assertFalse(sessionService.estConnecte());
        assertThrows(ConnexionException.class, sessionService::getUtilisateur);
    }

    @Test
    void actualiserNeReconnectePasApresDeconnexion() {
        Patient patient = mock(Patient.class);
        sessionService.connecter(patient);
        sessionService.deconnecter();

        sessionService.actualiser(patient);

        assertFalse(sessionService.estConnecte());
    }

    @Test
    void actualiserRemplaceLeMemeUtilisateur() {
        Patient ancien = mock(Patient.class);
        Patient modifie = mock(Patient.class);
        when(ancien.getId()).thenReturn(1L);
        when(modifie.getId()).thenReturn(1L);
        sessionService.connecter(ancien);

        sessionService.actualiser(modifie);

        assertSame(modifie, sessionService.getUtilisateur());
    }
}
