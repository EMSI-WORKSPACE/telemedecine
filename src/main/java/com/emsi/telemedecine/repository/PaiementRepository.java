package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Paiement;
import com.emsi.telemedecine.enums.ModePaiement;
import com.emsi.telemedecine.enums.StatutPaiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {
    Optional<Paiement> findByConsultationId(Long consultationId);
    List<Paiement> findByStatutPaiement(StatutPaiement statutPaiement);
    List<Paiement> findByModePaiement(ModePaiement modePaiement);
}