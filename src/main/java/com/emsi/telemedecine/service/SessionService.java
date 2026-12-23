package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.exception.ConnexionException;
import org.springframework.stereotype.Service;

import java.util.Objects;

/** Garde en mémoire l'utilisateur connecté à l'application. */
@Service
public class SessionService {

    private User utilisateur;

    public void connecter(User utilisateur) {
        this.utilisateur = Objects.requireNonNull(utilisateur);
    }

    public void deconnecter() {
        utilisateur = null;
    }

    public boolean estConnecte() {
        return utilisateur != null;
    }

    public User getUtilisateur() {
        if (!estConnecte()) {
            throw new ConnexionException("Aucun utilisateur connecté.");
        }
        return utilisateur;
    }

    /** Remplace les données de l'utilisateur, seulement s'il est toujours connecté. */
    public void actualiser(User utilisateurModifie) {
        if (estConnecte() && Objects.equals(utilisateur.getId(), utilisateurModifie.getId())) {
            utilisateur = utilisateurModifie;
        }
    }
}
