package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.CompteRendu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompteRenduRepository extends JpaRepository<CompteRendu, Long> {
    Optional<CompteRendu> findByConsultationId(Long consultationId);
}