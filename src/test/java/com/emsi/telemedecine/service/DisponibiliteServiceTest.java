package com.emsi.telemedecine.service;

import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.OperationInterditeException;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@Transactional // chaque test est annulé à la fin
class DisponibiliteServiceTest extends BaseH2Test {

    private final LocalDate date = LocalDate.now().plusDays(20);
    private final LocalTime dixHeures = LocalTime.of(10, 0);

    @Test
    void ajoutPuisSuppression() {
        Long creneau = creerCreneau(mansouri(), date, dixHeures);
        assertTrue(estLibre(mansouri(), creneau));

        disponibiliteService.supprimer(mansouri(), creneau);
        assertFalse(estLibre(mansouri(), creneau));
    }

    @Test
    void chevauchementRefuseMaisCreneauxVoisinsAcceptes() {
        creerCreneau(mansouri(), date, dixHeures);
        assertThrows(CreneauIndisponibleException.class,
                () -> creerCreneau(mansouri(), date, LocalTime.of(10, 15)));
        assertDoesNotThrow(() -> creerCreneau(mansouri(), date, LocalTime.of(10, 30)));
    }

    @Test
    void creneauPasseOuHeuresInverseesRefuses() {
        assertThrows(DonneesInvalidesException.class,
                () -> creerCreneau(mansouri(), LocalDate.now().minusDays(1), dixHeures));
        assertThrows(DonneesInvalidesException.class,
                () -> disponibiliteService.ajouter(mansouri(), date, dixHeures, dixHeures));
    }

    @Test
    void suppressionRefuseeSiReserveOuAutreMedecin() {
        Long creneau = creerCreneau(mansouri(), date, dixHeures);
        assertThrows(OperationInterditeException.class, () -> disponibiliteService.supprimer(tazi(), creneau));

        rendezVousService.reserver(youssef(), creneau, "Contrôle", null);
        assertThrows(OperationInterditeException.class, () -> disponibiliteService.supprimer(mansouri(), creneau));
    }
}
