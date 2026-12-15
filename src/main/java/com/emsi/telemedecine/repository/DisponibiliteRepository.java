package com.emsi.telemedecine.repository;

import com.emsi.telemedecine.entity.Disponibilite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {
    List<Disponibilite> findByMedecin_IdAndDate(Long medecinId, LocalDate date);
}
