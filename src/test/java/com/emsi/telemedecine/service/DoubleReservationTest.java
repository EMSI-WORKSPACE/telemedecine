package com.emsi.telemedecine.service;

import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Deux patients réservent le même créneau au même moment (sans @Transactional : vraies transactions). */
class DoubleReservationTest extends BaseH2Test {

    @RepeatedTest(10)
    void unSeulDesDeuxThreadsReussit(RepetitionInfo repetition) throws Exception {
        LocalDate date = LocalDate.now().plusDays(60);
        LocalTime heure = LocalTime.of(8, 0).plusHours(repetition.getCurrentRepetition());
        Long creneau = creerCreneau(mansouri(), date, heure);

        CyclicBarrier depart = new CyclicBarrier(2); // les deux threads partent ensemble
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> resultats = List.of(
                    threads.submit(reservation(depart, youssef(), creneau)),
                    threads.submit(reservation(depart, salma(), creneau)));
            boolean premier = resultats.get(0).get(20, TimeUnit.SECONDS);
            boolean second = resultats.get(1).get(20, TimeUnit.SECONDS);
            assertTrue(premier ^ second, "Une seule réservation doit réussir");
        } finally {
            threads.shutdownNow();
        }

        long enBase = rendezVousService.agenda(mansouri(), date, date).stream()
                .filter(r -> r.heure().equals(heure)).count();
        assertEquals(1, enBase);
    }

    // Vrai si la réservation réussit, faux si le créneau est déjà pris
    private Callable<Boolean> reservation(CyclicBarrier depart, Long patientId, Long creneauId) {
        return () -> {
            depart.await(10, TimeUnit.SECONDS);
            try {
                rendezVousService.reserver(patientId, creneauId, "Test simultané", null);
                return true;
            } catch (CreneauIndisponibleException e) {
                return false;
            }
        };
    }
}
