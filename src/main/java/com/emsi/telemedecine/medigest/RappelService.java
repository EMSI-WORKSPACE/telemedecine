package com.emsi.telemedecine.medigest;

import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.repository.RendezVousRepository;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Configuration
@EnableScheduling
public class RappelService {
    private final RendezVousRepository rendezVous;
    private final JavaMailSender mail;
    private final String expediteur;

    public RappelService(RendezVousRepository rendezVous, JavaMailSender mail,
                         @Value("${spring.mail.username:}") String expediteur) {
        this.rendezVous = rendezVous;
        this.mail = mail;
        this.expediteur = expediteur;
    }

    /** Hourly: remind confirmed appointments of tomorrow, once each. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
    @Transactional
    public void envoyerRappels() {
        if (expediteur.isBlank()) return;
        LocalDate demain = LocalDate.now().plusDays(1);
        for (RendezVous r : rendezVous.findByStatut(StatutRendezVous.CONFIRME)) {
            if (r.isRappelEnvoye() || !demain.equals(r.getDate())) continue;
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(expediteur);
            m.setTo(r.getPatient().getEmail());
            m.setSubject("MediGest - Rappel de rendez-vous");
            m.setText("Bonjour " + r.getPatient().getPrenom() + ",\nRappel : rendez-vous le "
                    + DateHelper.format(r.getDate()) + " à " + DateHelper.format(r.getHeure()) + ".");
            try {
                mail.send(m);
                r.setRappelEnvoye(true);
            } catch (Exception e) {
                LoggerFactory.getLogger(RappelService.class).warn("Rappel non envoyé (RDV {})", r.getId(), e);
            }
        }
    }
}
