package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.Specialite;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.enums.TriMedecin;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.MedecinRepository;
import com.emsi.telemedecine.repository.SpecialiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Recherche des médecins validés, avec filtres et tri. */
@Service
public class RechercheMedecinService {

    private final MedecinRepository medecinRepository;
    private final SpecialiteRepository specialiteRepository;

    public RechercheMedecinService(MedecinRepository medecinRepository,
                                   SpecialiteRepository specialiteRepository) {
        this.medecinRepository = medecinRepository;
        this.specialiteRepository = specialiteRepository;
    }

    @Transactional(readOnly = true)
    public List<String> listerSpecialites() {
        return specialiteRepository.findAll().stream()
                .map(Specialite::getNom)
                .sorted(Collator.getInstance(Locale.FRENCH))
                .toList();
    }

    // La transaction reste ouverte pour lire la spécialité (chargement LAZY)
    @Transactional(readOnly = true)
    public List<MedecinResultat> rechercher(CriteresMedecin criteres) {
        if (criteres.experienceMinimale() < 0) {
            throw new DonneesInvalidesException("L'expérience minimale ne peut pas être négative.");
        }

        return medecinRepository.findByStatut(StatutMedecin.VALIDE).stream()
                .filter(medecin -> Boolean.TRUE.equals(medecin.getActif()))
                .map(this::versResultat)
                .filter(medecin -> correspondAuNom(medecin, criteres.nom()))
                .filter(medecin -> criteres.specialite() == null
                        || criteres.specialite().equals(medecin.specialite()))
                .filter(medecin -> medecin.anneesExperience() >= criteres.experienceMinimale())
                .sorted(creerComparateur(criteres.tri(), criteres.croissant()))
                .toList();
    }

    private MedecinResultat versResultat(Medecin medecin) {
        return new MedecinResultat(medecin.getId(), medecin.getNom(), medecin.getPrenom(),
                medecin.getSpecialite().getNom(), medecin.getAnneesExperience(), medecin.getDescription());
    }

    // Accepte « nom », « prénom », « prénom nom » ou « nom prénom »
    private boolean correspondAuNom(MedecinResultat medecin, String recherche) {
        if (StringHelper.isBlank(recherche)) {
            return true;
        }
        String texte = recherche.trim().toLowerCase(Locale.ROOT);
        String prenomNom = (medecin.prenom() + " " + medecin.nom()).toLowerCase(Locale.ROOT);
        String nomPrenom = (medecin.nom() + " " + medecin.prenom()).toLowerCase(Locale.ROOT);
        return prenomNom.contains(texte) || nomPrenom.contains(texte);
    }

    private Comparator<MedecinResultat> creerComparateur(TriMedecin tri, boolean croissant) {
        // Collator : ordre alphabétique français, accents compris
        Collator ordreFrancais = Collator.getInstance(Locale.FRENCH);
        Comparator<MedecinResultat> parNom = Comparator
                .comparing(MedecinResultat::nom, ordreFrancais)
                .thenComparing(MedecinResultat::prenom, ordreFrancais);

        Comparator<MedecinResultat> comparateur = switch (tri) {
            case NOM -> parNom;
            case SPECIALITE -> Comparator.comparing(MedecinResultat::specialite, ordreFrancais);
            case EXPERIENCE -> Comparator.comparingInt(MedecinResultat::anneesExperience);
        };

        // En cas d'égalité, on garde l'ordre des noms
        return (croissant ? comparateur : comparateur.reversed()).thenComparing(parNom);
    }
}
