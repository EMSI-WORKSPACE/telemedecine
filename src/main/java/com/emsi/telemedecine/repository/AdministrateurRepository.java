package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Administrateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministrateurRepository
        extends JpaRepository<Administrateur, Long> {
}
