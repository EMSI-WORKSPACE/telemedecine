package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Disponibilite;
import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.OperationInterditeException;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.repository.DisponibiliteRepository;
import com.emsi.telemedecine.repository.RendezVousRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Créneaux de disponibilité des médecins. */
@Service
public class DisponibiliteService {

    private final DisponibiliteRepository disponibiliteRepository;
    private final RendezVousRepository rendezVousRepository;
    private final EntityManager entityManager;

    public DisponibiliteService(DisponibiliteRepository disponibiliteRepository,
                                RendezVousRepository rendezVousRepository, EntityManager entityManager) {
        this.disponibiliteRepository = disponibiliteRepository;
        this.rendezVousRepository = rendezVousRepository;
        this.entityManager = entityManager;
    }

    /** Créneaux du médecin à partir d'aujourd'hui, libres ou non. */
    @Transactional(readOnly = true)
    public List<Creneau> listerCreneaux(Long medecinId) {
        return entityManager.createQuery("""
                        select d from Disponibilite d
                        where d.medecin.id = :medecinId and d.date >= :aujourdhui
                        order by d.date, d.heureDebut""", Disponibilite.class)
                .setParameter("medecinId", medecinId)
                .setParameter("aujourdhui", LocalDate.now())
                .getResultStream()
                .map(d -> new Creneau(d.getId(), d.getDate(), d.getHeureDebut(), d.getHeureFin(),
                        estLibre(d), estReserve(d)))
                .toList();
    }

    /** Créneaux que le patient peut encore réserver. */
    @Transactional(readOnly = true)
    public List<Creneau> listerCreneauxLibres(Long medecinId) {
        return listerCreneaux(medecinId).stream().filter(Creneau::libre).toList();
    }

    @Transactional
    public void ajouter(Long medecinId, LocalDate date, LocalTime debut, LocalTime fin) {
        if (!fin.isAfter(debut)) {
            throw new DonneesInvalidesException("L'heure de fin doit être après l'heure de début.");
        }
        if (!DateHelper.isFuture(date, debut)) {
            throw new DonneesInvalidesException("Le créneau doit être dans le futur.");
        }
        boolean chevauchement = disponibiliteRepository.findByMedecin_IdAndDate(medecinId, date).stream()
                .anyMatch(d -> DateHelper.overlaps(debut, fin, d.getHeureDebut(), d.getHeureFin()));
        if (chevauchement) {
            throw new CreneauIndisponibleException("Ce créneau en chevauche un autre.");
        }
        Medecin medecin = entityManager.getReference(Medecin.class, medecinId);
        disponibiliteRepository.save(new Disponibilite(medecin, date, debut, fin, true, null));
    }

    @Transactional
    public void supprimer(Long medecinId, Long creneauId) {
        Disponibilite creneau = verrouiller(creneauId);
        if (!creneau.getMedecin().getId().equals(medecinId)) {
            throw new OperationInterditeException("Ce créneau appartient à un autre médecin.");
        }
        if (estReserve(creneau)) {
            throw new OperationInterditeException("Ce créneau est réservé : refusez d'abord le rendez-vous.");
        }
        disponibiliteRepository.delete(creneau);
    }

    // ----- Méthodes utilisées par RendezVousService, dans sa transaction -----

    // Verrou en base : une autre transaction attend ici la fin de la nôtre
    Disponibilite verrouiller(Long creneauId) {
        Disponibilite creneau = entityManager.find(Disponibilite.class, creneauId, LockModeType.PESSIMISTIC_WRITE);
        if (creneau == null) {
            throw new CreneauIndisponibleException("Ce créneau n'existe plus.");
        }
        return creneau;
    }

    void occuper(Disponibilite creneau, RendezVous rendezVous) {
        creneau.setDisponible(false);
        creneau.setRendezVous(rendezVous);
    }

    void liberer(RendezVous rendezVous) {
        entityManager.createQuery("select d from Disponibilite d where d.rendezVous = :rendezVous", Disponibilite.class)
                .setParameter("rendezVous", rendezVous)
                .getResultList()
                .forEach(creneau -> {
                    creneau.setDisponible(true);
                    creneau.setRendezVous(null);
                });
    }

    boolean estLibre(Disponibilite creneau) {
        return creneau.isDisponible() && !estReserve(creneau)
                && DateHelper.isFuture(creneau.getDate(), creneau.getHeureDebut());
    }

    private boolean estReserve(Disponibilite creneau) {
        return creneau.getRendezVous() != null
                || rendezVousRepository.findByMedecinIdAndDate(creneau.getMedecin().getId(), creneau.getDate())
                .stream().anyMatch(rendezVous -> commencePendant(rendezVous, creneau));
    }

    // Vrai si un rendez-vous actif commence pendant le créneau
    static boolean commencePendant(RendezVous rendezVous, Disponibilite creneau) {
        return estActif(rendezVous)
                && rendezVous.getDate().equals(creneau.getDate())
                && !rendezVous.getHeure().isBefore(creneau.getHeureDebut())
                && rendezVous.getHeure().isBefore(creneau.getHeureFin());
    }

    static boolean estActif(RendezVous rendezVous) {
        return rendezVous.getStatut() != StatutRendezVous.ANNULE
                && rendezVous.getStatut() != StatutRendezVous.REFUSE;
    }
}
