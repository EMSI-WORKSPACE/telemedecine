package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.enums.StatutMedecin;
import com.emsi.telemedecine.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public record ConnexionResultat(User user, Role role, String redirectionUrl) {
    }

    public User login(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalArgumentException("Email et mot de passe obligatoires.");
        }

        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable."));

        if (!Boolean.TRUE.equals(user.getActif())) {
            throw new IllegalStateException("Ce compte est désactivé.");
        }

        if (!Objects.equals(user.getMotDePasse(), motDePasse)) {
            throw new IllegalArgumentException("Mot de passe incorrect.");
        }

        if (user.getRole() == Role.MEDECIN && user instanceof Medecin medecin) {
            if (medecin.getStatut() != StatutMedecin.VALIDE) {
                throw new IllegalStateException("Le compte médecin n'est pas encore validé.");
            }
        }

        return user;
    }

    public String determinerPageRedirection(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Rôle utilisateur manquant.");
        }

        return switch (role) {
            case PATIENT -> "/patient/dashboard";
            case MEDECIN -> "/medecin/dashboard";
            case ADMIN -> "/admin/dashboard";
        };
    }

    public ConnexionResultat seConnecterEtRediriger(String email, String motDePasse) {
        User user = login(email, motDePasse);
        Role role = user.getRole();
        String pageCible = determinerPageRedirection(role);
        return new ConnexionResultat(user, role, pageCible);
    }

    public boolean aLeRole(User user, Role roleAttendu) {
        return user != null && roleAttendu != null && user.getRole() == roleAttendu;
    }

    public void verifierRole(User user, Role roleAttendu) {
        if (!aLeRole(user, roleAttendu)) {
            throw new SecurityException("Accès refusé pour le rôle : " + (user != null ? user.getRole() : "AUCUN"));
        }
    }
}