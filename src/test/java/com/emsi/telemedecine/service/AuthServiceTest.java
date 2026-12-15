package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginEtRedirectionPatient() {
        Patient patient = mock(Patient.class);
        when(patient.getMotDePasse()).thenReturn("pass123");
        when(patient.getActif()).thenReturn(true);
        when(patient.getRole()).thenReturn(Role.PATIENT);

        when(userRepository.findByEmail("patient@test.com")).thenReturn(Optional.of(patient));

        AuthService.ConnexionResultat res = authService.seConnecterEtRediriger("patient@test.com", "pass123");

        assertEquals(Role.PATIENT, res.role());
        assertEquals("/patient/dashboard", res.redirectionUrl());
    }

    @Test
    void loginMedecinValideRedirection() {
        Medecin medecin = mock(Medecin.class);
        when(medecin.getMotDePasse()).thenReturn("pass123");
        when(medecin.getActif()).thenReturn(true);
        when(medecin.getRole()).thenReturn(Role.MEDECIN);
        when(medecin.getStatut()).thenReturn(StatutMedecin.VALIDE);

        when(userRepository.findByEmail("doc@test.com")).thenReturn(Optional.of(medecin));

        AuthService.ConnexionResultat res = authService.seConnecterEtRediriger("doc@test.com", "pass123");

        assertEquals(Role.MEDECIN, res.role());
        assertEquals("/medecin/dashboard", res.redirectionUrl());
    }

    @Test
    void loginMedecinNonValideBloque() {
        Medecin medecin = mock(Medecin.class);
        when(medecin.getMotDePasse()).thenReturn("pass123");
        when(medecin.getActif()).thenReturn(true);
        when(medecin.getRole()).thenReturn(Role.MEDECIN);
        when(medecin.getStatut()).thenReturn(StatutMedecin.EN_ATTENTE);

        when(userRepository.findByEmail("attente@test.com")).thenReturn(Optional.of(medecin));

        assertThrows(IllegalStateException.class,
                () -> authService.seConnecterEtRediriger("attente@test.com", "pass123"));
    }

    @Test
    void loginCompteInactifBloque() {
        Patient patient = mock(Patient.class);
        when(patient.getActif()).thenReturn(false);

        when(userRepository.findByEmail("off@test.com")).thenReturn(Optional.of(patient));

        assertThrows(IllegalStateException.class,
                () -> authService.seConnecterEtRediriger("off@test.com", "pass123"));
    }

    @Test
    void loginMauvaisMotDePasse() {
        Patient patient = mock(Patient.class);
        when(patient.getMotDePasse()).thenReturn("pass123");
        when(patient.getActif()).thenReturn(true);

        when(userRepository.findByEmail("patient@test.com")).thenReturn(Optional.of(patient));

        assertThrows(IllegalArgumentException.class,
                () -> authService.seConnecterEtRediriger("patient@test.com", "mauvais"));
    }
}