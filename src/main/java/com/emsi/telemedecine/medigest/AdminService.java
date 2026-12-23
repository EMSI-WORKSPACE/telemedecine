package com.emsi.telemedecine.medigest;

import com.emsi.telemedecine.entity.*;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class AdminService {
    private final UserRepository users;
    private final DossierMedicalRepository dossiers;
    private final SpecialiteRepository specialites;

    public AdminService(UserRepository users, DossierMedicalRepository dossiers, SpecialiteRepository specialites) {
        this.users = users;
        this.dossiers = dossiers;
        this.specialites = specialites;
    }

    public List<Object[]> lister() {
        return users.findAll().stream().map(u -> new Object[]{u.getId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), u.getRole(), u.getActif(),
                u instanceof Medecin m ? m.getStatut() : ""}).toList();
    }

    public List<Choix> specialites() {
        return specialites.findAll().stream().map(s -> new Choix(s.getId(), s.getNom())).toList();
    }

    public void creer(String role, String nom, String prenom, String email, String tel, String mdp,
                      String numeroOrdre, Long specialiteId) {
        valider(nom, prenom, email);
        email = email.trim().toLowerCase(java.util.Locale.ROOT);
        if (mdp.isBlank()) throw new IllegalArgumentException("Mot de passe obligatoire.");
        if (users.existsByEmail(email.trim())) throw new IllegalArgumentException("Email déjà utilisé.");
        switch (role) {
            case "PATIENT" -> {
                Patient p = users.save(new Patient(nom, prenom, email.trim(), tel, mdp, null, null));
                dossiers.save(new DossierMedical(null, null, LocalDate.now(), p));
            }
            case "MEDECIN" -> {
                if (numeroOrdre.isBlank() || specialiteId == null)
                    throw new IllegalArgumentException("Numéro d'ordre et spécialité obligatoires.");
                users.save(new Medecin(nom, prenom, email.trim(), tel, mdp, numeroOrdre, null, 0,
                        StatutMedecin.VALIDE, specialites.findById(specialiteId).orElseThrow()));
            }
            default -> users.save(new Administrateur(nom, prenom, email.trim(), tel, mdp));
        }
    }

    public void modifier(Long id, String nom, String prenom, String email, String tel) {
        valider(nom, prenom, email);
        email = email.trim().toLowerCase(java.util.Locale.ROOT);
        User u = users.findById(id).orElseThrow();
        if (!u.getEmail().equals(email.trim()) && users.existsByEmail(email.trim()))
            throw new IllegalArgumentException("Email déjà utilisé.");
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setEmail(email.trim());
        u.setTelephone(tel);
    }

    public void basculerActif(Long id) {
        User u = users.findById(id).orElseThrow();
        u.setActif(!Boolean.TRUE.equals(u.getActif()));
    }

    public void statutMedecin(Long id, StatutMedecin statut) {
        if (!(users.findById(id).orElseThrow() instanceof Medecin m))
            throw new IllegalArgumentException("Ce compte n'est pas un médecin.");
        m.setStatut(statut);
    }

    private void valider(String nom, String prenom, String email) {
        if (nom.isBlank() || prenom.isBlank() || !email.contains("@"))
            throw new IllegalArgumentException("Nom, prénom et email valide obligatoires.");
    }
}
