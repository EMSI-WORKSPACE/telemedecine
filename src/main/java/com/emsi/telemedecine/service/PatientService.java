package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.DossierMedical;
import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.enums.ChampPatient;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.EmailDejaUtiliseException;
import com.emsi.telemedecine.exception.PatientIntrouvableException;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.DossierMedicalRepository;
import com.emsi.telemedecine.repository.PatientRepository;
import com.emsi.telemedecine.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Inscription et profil du patient. */
@Service
public class PatientService {

    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;
    private static final String FORMAT_EMAIL = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";
    private static final String FORMAT_TELEPHONE = "\\+?[0-9 ]{8,20}";

    // Mode strict : refuse par exemple le 31/02/2000
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final DossierMedicalRepository dossierMedicalRepository;

    public PatientService(PatientRepository patientRepository, UserRepository userRepository,
                          DossierMedicalRepository dossierMedicalRepository) {
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.dossierMedicalRepository = dossierMedicalRepository;
    }

    /** Crée le compte du patient et son dossier médical vide. */
    @Transactional
    public Patient inscrire(InscriptionPatient saisie) {
        String nom = lireTexteObligatoire(ChampPatient.NOM, saisie.nom(), 100);
        String prenom = lireTexteObligatoire(ChampPatient.PRENOM, saisie.prenom(), 100);
        String email = lireEmail(saisie.email());
        String telephone = lireTelephone(saisie.telephone());
        LocalDate dateNaissance = lireDateNaissance(saisie.dateNaissance());
        String adresse = lireTexteFacultatif(ChampPatient.ADRESSE, saisie.adresse(), 255);
        verifierMotDePasse(saisie.motDePasse(), saisie.confirmation());

        if (userRepository.existsByEmail(email)) {
            throw new EmailDejaUtiliseException(email);
        }

        // AuthService compare les mots de passe en clair : on garde le même format
        Patient patient = patientRepository.save(new Patient(nom, prenom, email, telephone,
                saisie.motDePasse(), dateNaissance, adresse));
        dossierMedicalRepository.save(new DossierMedical(null, null, LocalDate.now(), patient));
        return patient;
    }

    @Transactional(readOnly = true)
    public Patient chargerProfil(Long patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new PatientIntrouvableException(patientId));
    }

    @Transactional
    public Patient modifierProfil(Long patientId, ModificationProfil saisie) {
        String nom = lireTexteObligatoire(ChampPatient.NOM, saisie.nom(), 100);
        String prenom = lireTexteObligatoire(ChampPatient.PRENOM, saisie.prenom(), 100);
        String telephone = lireTelephone(saisie.telephone());
        LocalDate dateNaissance = lireDateNaissance(saisie.dateNaissance());
        String adresse = lireTexteFacultatif(ChampPatient.ADRESSE, saisie.adresse(), 255);

        Patient patient = chargerProfil(patientId);
        patient.setNom(nom);
        patient.setPrenom(prenom);
        patient.setTelephone(telephone);
        patient.setDateNaissance(dateNaissance);
        patient.setAdresse(adresse);
        return patientRepository.save(patient);
    }

    // ----- Contrôle des valeurs saisies -----

    private String lireTexteObligatoire(ChampPatient champ, String valeur, int longueurMax) {
        String texte = lireTexteFacultatif(champ, valeur, longueurMax);
        if (texte == null) {
            throw new DonneesInvalidesException(champ.getLibelle() + " est obligatoire.", champ);
        }
        return texte;
    }

    // Retourne null si le champ est vide
    private String lireTexteFacultatif(ChampPatient champ, String valeur, int longueurMax) {
        if (StringHelper.isBlank(valeur)) {
            return null;
        }
        String texte = valeur.trim();
        if (texte.length() > longueurMax) {
            throw new DonneesInvalidesException(champ.getLibelle() + " dépasse " + longueurMax + " caractères.", champ);
        }
        return texte;
    }

    private String lireEmail(String valeur) {
        String email = lireTexteObligatoire(ChampPatient.EMAIL, valeur, 150).toLowerCase(Locale.ROOT);
        if (!email.matches(FORMAT_EMAIL)) {
            throw new DonneesInvalidesException("L'email n'est pas valide (exemple : nom@domaine.ma).",
                    ChampPatient.EMAIL);
        }
        return email;
    }

    private String lireTelephone(String valeur) {
        String telephone = lireTexteFacultatif(ChampPatient.TELEPHONE, valeur, 30);
        if (telephone != null && !telephone.matches(FORMAT_TELEPHONE)) {
            throw new DonneesInvalidesException("Le téléphone n'est pas valide (exemple : 0612345678).",
                    ChampPatient.TELEPHONE);
        }
        return telephone;
    }

    private LocalDate lireDateNaissance(String valeur) {
        String texte = lireTexteObligatoire(ChampPatient.DATE_NAISSANCE, valeur, 10);
        LocalDate date;
        try {
            date = LocalDate.parse(texte, FORMAT_DATE);
        } catch (DateTimeParseException e) {
            throw new DonneesInvalidesException("La date de naissance doit être au format jj/mm/aaaa.",
                    ChampPatient.DATE_NAISSANCE);
        }
        if (date.isAfter(LocalDate.now())) {
            throw new DonneesInvalidesException("La date de naissance ne peut pas être dans le futur.",
                    ChampPatient.DATE_NAISSANCE);
        }
        return date;
    }

    private void verifierMotDePasse(String motDePasse, String confirmation) {
        if (StringHelper.isBlank(motDePasse) || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new DonneesInvalidesException("Le mot de passe doit contenir au moins "
                    + LONGUEUR_MIN_MOT_DE_PASSE + " caractères.", ChampPatient.MOT_DE_PASSE);
        }
        if (motDePasse.length() > 255) {
            throw new DonneesInvalidesException("Le mot de passe dépasse 255 caractères.", ChampPatient.MOT_DE_PASSE);
        }
        if (!motDePasse.equals(confirmation)) {
            throw new DonneesInvalidesException("Les deux mots de passe sont différents.", ChampPatient.CONFIRMATION);
        }
    }
}
