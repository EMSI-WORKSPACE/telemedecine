package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    List<RendezVous> findByPatientId(Long patientId);
    List<RendezVous> findByMedecinId(Long medecinId);
    List<RendezVous> findByMedecinIdAndDate(Long medecinId, LocalDate date);
    List<RendezVous> findByStatut(StatutRendezVous statut);
}