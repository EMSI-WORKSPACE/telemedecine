package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Ordonnance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrdonnanceRepository extends JpaRepository<Ordonnance, Long> {
    Optional<Ordonnance> findByConsultationId(Long consultationId);
    List<Ordonnance> findByConsultationRendezVousPatientId(Long patientId);
}