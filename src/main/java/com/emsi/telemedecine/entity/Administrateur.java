package com.emsi.telemedecine.entity;

import com.emsi.telemedecine.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "administrateur")
public class Administrateur extends User {

    protected Administrateur() {
        super();
    }

    public Administrateur(String nom, String prenom, String email,
                          String telephone, String motDePasse) {
        super(nom, prenom, email, telephone, motDePasse, Role.ADMIN);
    }
}
