package com.emsi.telemedecine.service;

import com.emsi.telemedecine.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;

/** Base commune : H2 en mémoire remplie par Flyway, sans toucher au dossier data/. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:tests;MODE=PostgreSQL;"
        + "DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH")
abstract class BaseH2Test {

    @Autowired
    UserRepository userRepository;
    @Autowired
    DisponibiliteService disponibiliteService;
    @Autowired
    RendezVousService rendezVousService;

    Long youssef() { return id("youssef.benali@telemed.ma"); }
    Long salma() { return id("salma.elamrani@telemed.ma"); }
    Long mansouri() { return id("dr.mansouri@telemed.ma"); }
    Long tazi() { return id("dr.tazi@telemed.ma"); }

    private Long id(String email) {
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    /** Ajoute un créneau de 30 minutes et retourne son id. */
    Long creerCreneau(Long medecinId, LocalDate date, LocalTime debut) {
        disponibiliteService.ajouter(medecinId, date, debut, debut.plusMinutes(30));
        return disponibiliteService.listerCreneaux(medecinId).stream()
                .filter(c -> c.date().equals(date) && c.debut().equals(debut))
                .findFirst().orElseThrow().id();
    }

    boolean estLibre(Long medecinId, Long creneauId) {
        return disponibiliteService.listerCreneauxLibres(medecinId).stream()
                .anyMatch(c -> c.id().equals(creneauId));
    }
}
