package com.emsi.telemedecine.service;

import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.OperationInterditeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@Transactional // chaque test est annulé à la fin
class RendezVousServiceTest extends BaseH2Test {

    private final LocalDate date = LocalDate.now().plusDays(30);
    private Long creneau;
    private Long autreCreneau;

    @BeforeEach
    void preparerCreneaux() {
        creneau = creerCreneau(mansouri(), date, LocalTime.of(9, 0));
        autreCreneau = creerCreneau(mansouri(), date.plusDays(1), LocalTime.of(11, 0));
    }

    @Test
    void reservationBloqueLeCreneau() {
        Long id = rendezVousService.reserver(youssef(), creneau, " Contrôle ", "Suivi");

        RendezVousResultat rendezVous = lire(id);
        assertEquals("Contrôle", rendezVous.motif());
        assertEquals(StatutRendezVous.EN_ATTENTE, rendezVous.statut());
        assertEquals(LocalTime.of(9, 0), rendezVous.heure());
        assertFalse(estLibre(mansouri(), creneau));
        assertThrows(CreneauIndisponibleException.class,
                () -> rendezVousService.reserver(salma(), creneau, "Contrôle", null));
    }

    @Test
    void motifObligatoire() {
        assertThrows(DonneesInvalidesException.class,
                () -> rendezVousService.reserver(youssef(), creneau, " ", null));
    }

    @Test
    void patientDejaOccupeALaMemeHeure() {
        Long chezTazi = creerCreneau(tazi(), date, LocalTime.of(9, 0));
        rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        assertThrows(CreneauIndisponibleException.class,
                () -> rendezVousService.reserver(youssef(), chezTazi, "Peau", null));
    }

    @Test
    void changementDeCreneauLibereLAncienEtRedemandeConfirmation() {
        Long id = rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        rendezVousService.accepter(mansouri(), id);

        rendezVousService.modifier(youssef(), id, autreCreneau, "Bilan", null);

        assertEquals(date.plusDays(1), lire(id).date());
        assertEquals("Bilan", lire(id).motif());
        assertEquals(StatutRendezVous.EN_ATTENTE, lire(id).statut());
        assertTrue(estLibre(mansouri(), creneau));
        assertFalse(estLibre(mansouri(), autreCreneau));
    }

    @Test
    void modificationDuMotifGardeLeCreneauEtLeStatut() {
        Long id = rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        rendezVousService.accepter(mansouri(), id);
        rendezVousService.modifier(youssef(), id, null, "Bilan", null);
        assertEquals(StatutRendezVous.CONFIRME, lire(id).statut());
        assertFalse(estLibre(mansouri(), creneau));
    }

    @Test
    void annulationLibereLeCreneau() {
        Long id = rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        assertThrows(OperationInterditeException.class, () -> rendezVousService.annuler(salma(), id));

        rendezVousService.annuler(youssef(), id);

        assertEquals(StatutRendezVous.ANNULE, lire(id).statut());
        assertThrows(OperationInterditeException.class, () -> rendezVousService.annuler(youssef(), id));
        assertDoesNotThrow(() -> rendezVousService.reserver(salma(), creneau, "Contrôle", null));
    }

    @Test
    void refusLibereLeCreneau() {
        Long id = rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        assertThrows(OperationInterditeException.class, () -> rendezVousService.refuser(tazi(), id));

        rendezVousService.refuser(mansouri(), id);

        assertEquals(StatutRendezVous.REFUSE, lire(id).statut());
        assertTrue(estLibre(mansouri(), creneau));
        assertThrows(OperationInterditeException.class, () -> rendezVousService.accepter(mansouri(), id));
    }

    @Test
    void agendaLimiteAuxDatesEtSansAnnules() {
        rendezVousService.reserver(youssef(), creneau, "Jour 1", null);
        Long lendemain = rendezVousService.reserver(youssef(), autreCreneau, "Jour 2", null);

        assertEquals(1, rendezVousService.agenda(mansouri(), date, date).size());
        assertEquals(2, rendezVousService.agenda(mansouri(), date, date.plusDays(6)).size());

        rendezVousService.annuler(youssef(), lendemain);
        assertEquals(1, rendezVousService.agenda(mansouri(), date, date.plusDays(6)).size());
    }

    private RendezVousResultat lire(Long id) {
        return rendezVousService.listerPourPatient(youssef()).stream()
                .filter(r -> r.id().equals(id)).findFirst().orElseThrow();
    }
}
