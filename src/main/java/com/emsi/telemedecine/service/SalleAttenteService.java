package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Consultation;
import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutConsultation;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.exception.OperationInterditeException;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.ConsultationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Salle d'attente : un patient présent a une Consultation EN_ATTENTE pour un rendez-vous du jour. */
@Service
public class SalleAttenteService {

    private final ConsultationRepository consultationRepository;
    private final RendezVousService rendezVousService;

    public SalleAttenteService(ConsultationRepository consultationRepository, RendezVousService rendezVousService) {
        this.consultationRepository = consultationRepository;
        this.rendezVousService = rendezVousService;
    }

    @Transactional
    public void signalerPresence(Long patientId, Long rendezVousId) {
        RendezVous rendezVous = rendezVousService.verrouiller(rendezVousId);
        if (!rendezVous.getPatient().getId().equals(patientId)) {
            throw new OperationInterditeException("Ce rendez-vous appartient à un autre patient.");
        }
        if (rendezVous.getStatut() != StatutRendezVous.CONFIRME || !rendezVous.getDate().equals(LocalDate.now())) {
            throw new OperationInterditeException("Il faut un rendez-vous confirmé et prévu aujourd'hui.");
        }
        if (consultationRepository.findByRendezVousId(rendezVousId).isPresent()) {
            throw new OperationInterditeException("Votre présence est déjà signalée.");
        }
        consultationRepository.save(new Consultation(null, rendezVous, null, null, StatutConsultation.EN_ATTENTE));
    }

    /** File du médecin, par heure de rendez-vous. */
    @Transactional(readOnly = true)
    public List<PlaceAttente> fileDuMedecin(Long medecinId) {
        List<RendezVous> presents = consultationRepository.findByRendezVousMedecinId(medecinId).stream()
                .filter(this::estEnAttente)
                .map(Consultation::getRendezVous)
                .sorted(Comparator.comparing(RendezVous::getHeure).thenComparing(RendezVous::getId))
                .toList();

        List<PlaceAttente> file = new ArrayList<>();
        for (RendezVous r : presents) {
            file.add(new PlaceAttente(file.size() + 1, r.getId(),
                    StringHelper.fullName(r.getPatient().getPrenom(), r.getPatient().getNom()),
                    StringHelper.fullName(r.getMedecin().getPrenom(), r.getMedecin().getNom()),
                    r.getHeure(), r.getMotif()));
        }
        return file;
    }

    /** Places du patient seulement : il ne voit pas les autres patients. */
    @Transactional(readOnly = true)
    public List<PlaceAttente> placesDuPatient(Long patientId) {
        return consultationRepository.findByRendezVousPatientId(patientId).stream()
                .filter(this::estEnAttente)
                .map(Consultation::getRendezVous)
                .flatMap(r -> fileDuMedecin(r.getMedecin().getId()).stream()
                        .filter(place -> place.rendezVousId().equals(r.getId())))
                .toList();
    }

    private boolean estEnAttente(Consultation consultation) {
        return consultation.getStatut() == StatutConsultation.EN_ATTENTE
                && consultation.getRendezVous().getStatut() == StatutRendezVous.CONFIRME
                && consultation.getRendezVous().getDate().equals(LocalDate.now());
    }
}
