package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Specialite;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.enums.TriMedecin;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.repository.MedecinRepository;
import com.emsi.telemedecine.repository.SpecialiteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RechercheMedecinServiceTest {

    private final MedecinRepository medecinRepository = mock(MedecinRepository.class);
    private final SpecialiteRepository specialiteRepository = mock(SpecialiteRepository.class);
    private final RechercheMedecinService service =
            new RechercheMedecinService(medecinRepository, specialiteRepository);

    @BeforeEach
    void preparerMedecins() {
        Medecin inactif = medecin("Zahra", "Ali", "Cardiologie", 20);
        inactif.setActif(false);
        List<Medecin> medecins = List.of(
                medecin("Tazi", "Nadia", "Dermatologie", 5),
                medecin("Mansouri", "Karim", "Cardiologie", 8),
                medecin("Émir", "Lina", "Cardiologie", 5),
                inactif);
        // Seuls les médecins VALIDE sont demandés au repository
        when(medecinRepository.findByStatut(StatutMedecin.VALIDE)).thenReturn(medecins);
    }

    @Test
    void sansFiltreRetourneLesMedecinsActifsTriesParNom() {
        assertEquals(List.of("Émir", "Mansouri", "Tazi"), noms("", null, 0, TriMedecin.NOM, true));
    }

    @Test
    void triDecroissantParNom() {
        assertEquals(List.of("Tazi", "Mansouri", "Émir"), noms("", null, 0, TriMedecin.NOM, false));
    }

    @Test
    void triParSpecialitePuisParNom() {
        assertEquals(List.of("Émir", "Mansouri", "Tazi"),
                noms("", null, 0, TriMedecin.SPECIALITE, true));
    }

    @Test
    void triParExperienceDecroissante() {
        assertEquals(List.of("Mansouri", "Émir", "Tazi"),
                noms("", null, 0, TriMedecin.EXPERIENCE, false));
    }

    @Test
    void filtreParNomSansTenirCompteDesMajuscules() {
        assertEquals(List.of("Mansouri"), noms(" karim MANS ", null, 0, TriMedecin.NOM, true));
        assertEquals(List.of("Mansouri"), noms("mansouri karim", null, 0, TriMedecin.NOM, true));
    }

    @Test
    void filtresSpecialiteEtExperienceCombines() {
        assertEquals(List.of("Mansouri"), noms(null, "Cardiologie", 6, TriMedecin.NOM, true));
    }

    @Test
    void aucunResultat() {
        assertTrue(noms("inconnu", null, 0, TriMedecin.NOM, true).isEmpty());
    }

    @Test
    void experienceNegativeRefusee() {
        assertThrows(DonneesInvalidesException.class, () -> noms("", null, -1, TriMedecin.NOM, true));
    }

    @Test
    void specialitesTriees() {
        when(specialiteRepository.findAll()).thenReturn(List.of(
                new Specialite("Dermatologie", null), new Specialite("Cardiologie", null)));
        assertEquals(List.of("Cardiologie", "Dermatologie"), service.listerSpecialites());
    }

    private List<String> noms(String nom, String specialite, int experience,
                              TriMedecin tri, boolean croissant) {
        return service.rechercher(new CriteresMedecin(nom, specialite, experience, tri, croissant))
                .stream().map(MedecinResultat::nom).toList();
    }

    private Medecin medecin(String nom, String prenom, String specialite, int experience) {
        return new Medecin(nom, prenom, nom + "@test.ma", null, "secret1", "ORD-" + nom, null,
                experience, StatutMedecin.VALIDE, new Specialite(specialite, null));
    }
}
