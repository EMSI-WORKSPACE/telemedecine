package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.LigneOrdonnance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneOrdonnanceRepository extends JpaRepository<LigneOrdonnance, Long> {
    List<LigneOrdonnance> findByOrdonnanceId(Long ordonnanceId);
}