package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Medecin;
import com.emsi.telemedecine.enums.StatutMedecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedecinRepository extends JpaRepository<Medecin, Long> {
    List<Medecin> findByStatut(StatutMedecin statut);

    List<Medecin> findBySpecialite_Id(Long specialiteId);
}
