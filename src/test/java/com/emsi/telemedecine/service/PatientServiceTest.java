package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.DossierMedical;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.enums.ChampPatient;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.EmailDejaUtiliseException;
import com.emsi.telemedecine.exception.PatientIntrouvableException;
import com.emsi.telemedecine.repository.DossierMedicalRepository;
import com.emsi.telemedecine.repository.PatientRepository;
import com.emsi.telemedecine.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DossierMedicalRepository dossierMedicalRepository;
    @InjectMocks
    private PatientService patientService;

    @Test
    void inscriptionCreeLePatientEtSonDossier() {
        when(patientRepository.save(any(Patient.class))).thenAnswer(appel -> appel.getArgument(0));

        Patient patient = patientService.inscrire(
                inscription(" Alaoui ", " Sara@Test.ma ", "15/04/1996", "secret1", "secret1"));

        assertEquals("Alaoui", patient.getNom());
        assertEquals("sara@test.ma", patient.getEmail());
        assertEquals(LocalDate.of(1996, 4, 15), patient.getDateNaissance());
        assertEquals(Role.PATIENT, patient.getRole());

        ArgumentCaptor<DossierMedical> dossier = ArgumentCaptor.forClass(DossierMedical.class);
        verify(dossierMedicalRepository).save(dossier.capture());
        assertSame(patient, dossier.getValue().getPatient());
    }

    @Test
    void inscriptionRefuseUnEmailDejaUtilise() {
        when(userRepository.existsByEmail("sara@test.ma")).thenReturn(true);

        assertThrows(EmailDejaUtiliseException.class, () -> patientService.inscrire(
                inscription("Alaoui", "sara@test.ma", "15/04/1996", "secret1", "secret1")));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void inscriptionRefuseUnNomVide() {
        verifierRefus(inscription("  ", "sara@test.ma", "15/04/1996", "secret1", "secret1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "sara", "sara@test", "sa ra@test.ma"})
    void inscriptionRefuseUnEmailInvalide(String email) {
        verifierRefus(inscription("Alaoui", email, "15/04/1996", "secret1", "secret1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1996-04-15", "31/02/2000"})
    void inscriptionRefuseUneDateInvalide(String date) {
        verifierRefus(inscription("Alaoui", "sara@test.ma", date, "secret1", "secret1"));
    }

    @Test
    void inscriptionRefuseUneDateFuture() {
        String demain = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        verifierRefus(inscription("Alaoui", "sara@test.ma", demain, "secret1", "secret1"));
    }

    @Test
    void inscriptionRefuseUnMotDePasseCourtOuDifferent() {
        verifierRefus(inscription("Alaoui", "sara@test.ma", "15/04/1996", "abc", "abc"));
        verifierRefus(inscription("Alaoui", "sara@test.ma", "15/04/1996", "secret1", "secret2"));
    }

    @Test
    void lErreurIndiqueLeChampConcerne() {
        DonneesInvalidesException erreur = assertThrows(DonneesInvalidesException.class,
                () -> patientService.inscrire(
                        inscription("Alaoui", "sara", "15/04/1996", "secret1", "secret1")));
        assertEquals(ChampPatient.EMAIL, erreur.getChamp());
    }

    @Test
    void modificationDuProfil() {
        Patient patient = new Patient("Alaoui", "Sara", "sara@test.ma", null, "secret1",
                LocalDate.of(1996, 4, 15), null);
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(patientRepository.save(patient)).thenReturn(patient);

        patientService.modifierProfil(1L,
                new ModificationProfil("Alami", "Sara", "0612345678", "16/04/1996", "Rabat"));

        assertEquals("Alami", patient.getNom());
        assertEquals("0612345678", patient.getTelephone());
        assertEquals(LocalDate.of(1996, 4, 16), patient.getDateNaissance());
        assertEquals("Rabat", patient.getAdresse());
        assertEquals("sara@test.ma", patient.getEmail());
    }

    @Test
    void modificationRefuseUnTelephoneInvalide() {
        ModificationProfil saisie = new ModificationProfil("Alami", "Sara", "abc", "16/04/1996", "");
        assertThrows(DonneesInvalidesException.class, () -> patientService.modifierProfil(1L, saisie));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void profilIntrouvable() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(PatientIntrouvableException.class, () -> patientService.chargerProfil(99L));
    }

    private void verifierRefus(InscriptionPatient saisie) {
        assertThrows(DonneesInvalidesException.class, () -> patientService.inscrire(saisie));
        verify(patientRepository, never()).save(any());
    }

    private InscriptionPatient inscription(String nom, String email, String date,
                                           String motDePasse, String confirmation) {
        return new InscriptionPatient(nom, "Sara", email, "0612345678", date, "Casablanca",
                motDePasse, confirmation);
    }
}
