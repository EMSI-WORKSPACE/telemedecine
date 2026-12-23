package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Disponibilite;
import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.OperationInterditeException;
import com.emsi.telemedecine.exception.PatientIntrouvableException;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.ConsultationRepository;
import com.emsi.telemedecine.repository.PatientRepository;
import com.emsi.telemedecine.repository.RendezVousRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Réservation et suivi des rendez-vous. */
@Service
public class RendezVousService {

    private final RendezVousRepository rendezVousRepository;
    private final PatientRepository patientRepository;
    private final ConsultationRepository consultationRepository;
    private final DisponibiliteService disponibiliteService;
    private final EntityManager entityManager;

    public RendezVousService(RendezVousRepository rendezVousRepository, PatientRepository patientRepository,
                             ConsultationRepository consultationRepository,
                             DisponibiliteService disponibiliteService, EntityManager entityManager) {
        this.rendezVousRepository = rendezVousRepository;
        this.patientRepository = patientRepository;
        this.consultationRepository = consultationRepository;
        this.disponibiliteService = disponibiliteService;
        this.entityManager = entityManager;
    }

    // ----- Actions du patient -----

    @Transactional
    public Long reserver(Long patientId, Long creneauId, String motif, String description) {
        verifierTextes(motif, description);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new PatientIntrouvableException(patientId));
        Disponibilite creneau = prendreCreneau(patientId, creneauId, null);

        RendezVous rendezVous = rendezVousRepository.save(new RendezVous(patient, creneau.getMedecin(),
                creneau.getDate(), creneau.getHeureDebut(), motif.trim(), description, StatutRendezVous.EN_ATTENTE));
        disponibiliteService.occuper(creneau, rendezVous);
        return rendezVous.getId();
    }

    /** Un nouveauCreneauId null garde le créneau actuel. */
    @Transactional
    public void modifier(Long patientId, Long rendezVousId, Long nouveauCreneauId, String motif, String description) {
        verifierTextes(motif, description);
        RendezVous rendezVous = chargerModifiable(patientId, rendezVousId);
        rendezVous.setMotif(motif.trim());
        rendezVous.setDescription(description);

        if (nouveauCreneauId != null) {
            Disponibilite creneau = prendreCreneau(patientId, nouveauCreneauId, rendezVous);
            if (!creneau.getMedecin().getId().equals(rendezVous.getMedecin().getId())) {
                throw new OperationInterditeException("Le nouveau créneau doit être chez le même médecin.");
            }
            disponibiliteService.liberer(rendezVous);
            entityManager.flush(); // libère l'ancien créneau avant d'occuper le nouveau (colonne UNIQUE)
            disponibiliteService.occuper(creneau, rendezVous);
            rendezVous.setDate(creneau.getDate());
            rendezVous.setHeure(creneau.getHeureDebut());
            rendezVous.setStatut(StatutRendezVous.EN_ATTENTE); // le médecin doit confirmer à nouveau
        }
    }

    @Transactional
    public void annuler(Long patientId, Long rendezVousId) {
        RendezVous rendezVous = chargerModifiable(patientId, rendezVousId);
        rendezVous.setStatut(StatutRendezVous.ANNULE);
        disponibiliteService.liberer(rendezVous);
    }

    @Transactional(readOnly = true)
    public List<RendezVousResultat> listerPourPatient(Long patientId) {
        return versResultats(rendezVousRepository.findByPatientId(patientId).stream());
    }

    // ----- Actions du médecin -----

    /** Rendez-vous non annulés du médecin entre deux dates incluses. */
    @Transactional(readOnly = true)
    public List<RendezVousResultat> agenda(Long medecinId, LocalDate debut, LocalDate fin) {
        return versResultats(rendezVousRepository.findByMedecinId(medecinId).stream()
                .filter(DisponibiliteService::estActif)
                .filter(r -> !r.getDate().isBefore(debut) && !r.getDate().isAfter(fin)));
    }

    @Transactional
    public void accepter(Long medecinId, Long rendezVousId) {
        RendezVous rendezVous = chargerDemande(medecinId, rendezVousId);
        if (rendezVous.getDate().isBefore(LocalDate.now())) {
            throw new OperationInterditeException("Ce rendez-vous est déjà passé.");
        }
        rendezVous.setStatut(StatutRendezVous.CONFIRME);
    }

    @Transactional
    public void refuser(Long medecinId, Long rendezVousId) {
        RendezVous rendezVous = chargerDemande(medecinId, rendezVousId);
        rendezVous.setStatut(StatutRendezVous.REFUSE);
        disponibiliteService.liberer(rendezVous);
    }

    // ----- Contrôles -----

    // Verrouille le rendez-vous : évite par exemple une annulation et une acceptation simultanées
    RendezVous verrouiller(Long rendezVousId) {
        RendezVous rendezVous = entityManager.find(RendezVous.class, rendezVousId, LockModeType.PESSIMISTIC_WRITE);
        if (rendezVous == null) {
            throw new OperationInterditeException("Ce rendez-vous n'existe plus.");
        }
        return rendezVous;
    }

    // Verrouille le créneau puis vérifie qu'il est libre : empêche la double réservation
    private Disponibilite prendreCreneau(Long patientId, Long creneauId, RendezVous rendezVousDeplace) {
        Disponibilite creneau = disponibiliteService.verrouiller(creneauId);
        Medecin medecin = creneau.getMedecin();
        if (medecin.getStatut() != StatutMedecin.VALIDE || !Boolean.TRUE.equals(medecin.getActif())
                || !disponibiliteService.estLibre(creneau)) {
            throw new CreneauIndisponibleException("Ce créneau n'est plus disponible. Choisissez-en un autre.");
        }
        boolean patientOccupe = rendezVousRepository.findByPatientId(patientId).stream()
                .filter(autre -> autre != rendezVousDeplace)
                .anyMatch(autre -> DisponibiliteService.commencePendant(autre, creneau));
        if (patientOccupe) {
            throw new CreneauIndisponibleException("Vous avez déjà un rendez-vous à cette heure.");
        }
        return creneau;
    }

    private RendezVous chargerModifiable(Long patientId, Long rendezVousId) {
        RendezVous rendezVous = verrouiller(rendezVousId);
        if (!rendezVous.getPatient().getId().equals(patientId)) {
            throw new OperationInterditeException("Ce rendez-vous appartient à un autre patient.");
        }
        boolean statutModifiable = rendezVous.getStatut() == StatutRendezVous.EN_ATTENTE
                || rendezVous.getStatut() == StatutRendezVous.CONFIRME;
        if (!statutModifiable || !DateHelper.isFuture(rendezVous.getDate(), rendezVous.getHeure())) {
            throw new OperationInterditeException("Ce rendez-vous est passé ou ne peut plus être changé.");
        }
        if (consultationRepository.findByRendezVousId(rendezVousId).isPresent()) {
            throw new OperationInterditeException("Vous êtes déjà en salle d'attente pour ce rendez-vous.");
        }
        return rendezVous;
    }

    private RendezVous chargerDemande(Long medecinId, Long rendezVousId) {
        RendezVous rendezVous = verrouiller(rendezVousId);
        if (!rendezVous.getMedecin().getId().equals(medecinId)) {
            throw new OperationInterditeException("Ce rendez-vous concerne un autre médecin.");
        }
        if (rendezVous.getStatut() != StatutRendezVous.EN_ATTENTE) {
            throw new OperationInterditeException("Seule une demande en attente peut être acceptée ou refusée.");
        }
        return rendezVous;
    }

    private void verifierTextes(String motif, String description) {
        if (StringHelper.isBlank(motif) || motif.trim().length() > 255) {
            throw new DonneesInvalidesException("Le motif est obligatoire (255 caractères maximum).");
        }
        if (description != null && description.length() > 1000) {
            throw new DonneesInvalidesException("La description dépasse 1000 caractères.");
        }
    }

    private List<RendezVousResultat> versResultats(Stream<RendezVous> rendezVous) {
        return rendezVous
                .sorted(Comparator.comparing(RendezVous::getDate).thenComparing(RendezVous::getHeure))
                .map(r -> new RendezVousResultat(r.getId(), r.getMedecin().getId(),
                        StringHelper.fullName(r.getMedecin().getPrenom(), r.getMedecin().getNom()),
                        StringHelper.fullName(r.getPatient().getPrenom(), r.getPatient().getNom()),
                        r.getDate(), r.getHeure(), r.getMotif(), r.getDescription(), r.getStatut()))
                .toList();
    }
}
