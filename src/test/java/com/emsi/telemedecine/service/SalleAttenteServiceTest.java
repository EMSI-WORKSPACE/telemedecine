package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Consultation;
import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutConsultation;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.exception.OperationInterditeException;
import com.emsi.telemedecine.repository.ConsultationRepository;
import com.emsi.telemedecine.repository.RendezVousRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional // chaque test est annulé à la fin
class SalleAttenteServiceTest extends BaseH2Test {

    @Autowired
    private SalleAttenteService salleAttenteService;
    @Autowired
    private RendezVousRepository rendezVousRepository;
    @Autowired
    private ConsultationRepository consultationRepository;

    @Test
    void fileTrieeParHeureEtPositionDuPatient() {
        Long tard = creerRendezVous(youssef(), LocalDate.now(), LocalTime.of(16, 0), StatutRendezVous.CONFIRME);
        Long tot = creerRendezVous(salma(), LocalDate.now(), LocalTime.of(15, 0), StatutRendezVous.CONFIRME);
        salleAttenteService.signalerPresence(youssef(), tard);
        salleAttenteService.signalerPresence(salma(), tot);

        assertEquals(List.of(tot, tard), salleAttenteService.fileDuMedecin(mansouri()).stream()
                .map(PlaceAttente::rendezVousId).toList());
        List<PlaceAttente> places = salleAttenteService.placesDuPatient(youssef());
        assertEquals(1, places.size());
        assertEquals(2, places.get(0).position());
    }

    @Test
    void leDebutDeLaConsultationSortLePatientDeLaFile() {
        Long id = creerRendezVous(youssef(), LocalDate.now(), LocalTime.of(16, 0), StatutRendezVous.CONFIRME);
        salleAttenteService.signalerPresence(youssef(), id);
        Consultation consultation = consultationRepository.findByRendezVousId(id).orElseThrow();
        consultation.setStatut(StatutConsultation.EN_COURS);

        assertTrue(salleAttenteService.fileDuMedecin(mansouri()).isEmpty());
        assertTrue(salleAttenteService.placesDuPatient(youssef()).isEmpty());
    }

    @Test
    void presenceRefusee() {
        LocalTime heure = LocalTime.of(16, 0);
        Long nonConfirme = creerRendezVous(youssef(), LocalDate.now(), heure, StatutRendezVous.EN_ATTENTE);
        Long demain = creerRendezVous(youssef(), LocalDate.now().plusDays(1), heure, StatutRendezVous.CONFIRME);
        Long valide = creerRendezVous(youssef(), LocalDate.now(), heure, StatutRendezVous.CONFIRME);

        verifierRefus(youssef(), nonConfirme);
        verifierRefus(youssef(), demain);
        verifierRefus(salma(), valide); // rendez-vous d'un autre patient
        salleAttenteService.signalerPresence(youssef(), valide);
        verifierRefus(youssef(), valide); // déjà présent
    }

    private void verifierRefus(Long patientId, Long rendezVousId) {
        assertThrows(OperationInterditeException.class,
                () -> salleAttenteService.signalerPresence(patientId, rendezVousId));
    }

    private Long creerRendezVous(Long patientId, LocalDate date, LocalTime heure, StatutRendezVous statut) {
        Patient patient = (Patient) userRepository.findById(patientId).orElseThrow();
        Medecin medecin = (Medecin) userRepository.findById(mansouri()).orElseThrow();
        return rendezVousRepository.save(
                new RendezVous(patient, medecin, date, heure, "Test", null, statut)).getId();
    }
}
