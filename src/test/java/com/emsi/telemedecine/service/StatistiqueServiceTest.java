package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.repository.RendezVousRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional // chaque test est annulé à la fin
class StatistiqueServiceTest extends BaseH2Test {

    // Année passée fixe : aucune donnée de test Flyway à ces dates
    private static final YearMonth MARS = YearMonth.of(2024, 3);

    @Autowired
    private StatistiqueService statistiqueService;
    @Autowired
    private RendezVousRepository rendezVousRepository;

    @Test
    void unPatientVenuDeuxFoisCompteUneSeuleFois() {
        creer(youssef(), mansouri(), MARS.atDay(5), StatutRendezVous.CONFIRME);
        creer(youssef(), mansouri(), MARS.atDay(5), StatutRendezVous.TERMINE);
        creer(youssef(), mansouri(), MARS.atDay(6), StatutRendezVous.EN_COURS);
        creer(salma(), mansouri(), MARS.atDay(6), StatutRendezVous.TERMINE);

        List<LigneStatistique> lignes = statistiqueService.parJour(mansouri(), MARS);

        assertEquals(32, lignes.size()); // total + 31 jours
        assertEquals(new LigneStatistique("Total du mois", 2, 4), lignes.get(0));
        assertEquals(new LigneStatistique("05/03/2024", 1, 2), lignes.get(5));
        assertEquals(new LigneStatistique("06/03/2024", 2, 2), lignes.get(6));
        assertEquals(new LigneStatistique("07/03/2024", 0, 0), lignes.get(7));
    }

    @Test
    void autresStatutsEtAutreMedecinExclus() {
        creer(youssef(), mansouri(), MARS.atDay(5), StatutRendezVous.EN_ATTENTE);
        creer(youssef(), mansouri(), MARS.atDay(5), StatutRendezVous.REFUSE);
        creer(youssef(), mansouri(), MARS.atDay(5), StatutRendezVous.ANNULE);
        creer(youssef(), tazi(), MARS.atDay(5), StatutRendezVous.TERMINE);

        assertEquals(0, statistiqueService.parJour(mansouri(), MARS).get(0).rendezVous());
        assertEquals(1, statistiqueService.parJour(tazi(), MARS).get(0).rendezVous());
    }

    @Test
    void limitesDuMoisEtDeLAnnee() {
        creer(youssef(), mansouri(), LocalDate.of(2023, 12, 31), StatutRendezVous.TERMINE);
        creer(youssef(), mansouri(), LocalDate.of(2024, 1, 1), StatutRendezVous.TERMINE);
        creer(youssef(), mansouri(), MARS.atEndOfMonth(), StatutRendezVous.TERMINE);
        creer(youssef(), mansouri(), LocalDate.of(2024, 12, 31), StatutRendezVous.TERMINE);

        List<LigneStatistique> annee = statistiqueService.parMois(mansouri(), 2024);

        assertEquals(13, annee.size()); // total + 12 mois
        assertEquals(new LigneStatistique("Total de l'année", 1, 3), annee.get(0));
        assertEquals(new LigneStatistique("janvier", 1, 1), annee.get(1));
        assertEquals(new LigneStatistique("mars", 1, 1), annee.get(3));
        assertEquals(new LigneStatistique("décembre", 1, 1), annee.get(12));
        assertEquals(1, statistiqueService.parJour(mansouri(), MARS).get(0).rendezVous());
    }

    @Test
    void rendezVousFutursExclus() {
        LocalDate aujourdhui = LocalDate.now();
        LocalDate demain = aujourdhui.plusDays(1);
        creer(salma(), tazi(), aujourdhui, StatutRendezVous.CONFIRME);
        creer(salma(), tazi(), demain, StatutRendezVous.CONFIRME);

        assertEquals(1, ligneDuJour(aujourdhui).rendezVous());
        assertEquals(0, ligneDuJour(demain).rendezVous());
    }

    private LigneStatistique ligneDuJour(LocalDate date) {
        return statistiqueService.parJour(tazi(), YearMonth.from(date)).get(date.getDayOfMonth());
    }

    private void creer(Long patientId, Long medecinId, LocalDate date, StatutRendezVous statut) {
        Patient patient = (Patient) userRepository.findById(patientId).orElseThrow();
        Medecin medecin = (Medecin) userRepository.findById(medecinId).orElseThrow();
        rendezVousRepository.save(
                new RendezVous(patient, medecin, date, LocalTime.of(10, 0), "Test", null, statut));
    }
}
