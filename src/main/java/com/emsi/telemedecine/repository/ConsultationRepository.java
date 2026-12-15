package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Consultation;
import com.emsi.telemedecine.enums.StatutConsultation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    Optional<Consultation> findByRendezVousId(Long rendezVousId);
    List<Consultation> findByStatut(StatutConsultation statut);
    List<Consultation> findByRendezVousMedecinId(Long medecinId);
    List<Consultation> findByRendezVousPatientId(Long patientId);
}