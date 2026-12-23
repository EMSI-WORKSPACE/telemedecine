package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.service.Creneau;
import com.emsi.telemedecine.service.DisponibiliteService;

import javax.swing.JButton;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/** Créneaux du médecin connecté : ajout et suppression. */
class DisponibilitesFrame extends JInternalFrame {

    private final DisponibiliteService disponibiliteService;
    private final Long medecinId;

    private final JSpinner champDate;
    private final JSpinner champDebut;
    private final JSpinner champFin;
    private final TableDonnees<Creneau> table = new TableDonnees<>(
            new String[]{"Date", "Début", "Fin", "État"}, "Aucun créneau. Ajoutez-en un ci-dessus.",
            c -> new Object[]{DateHelper.format(c.date()), DateHelper.format(c.debut()),
                    DateHelper.format(c.fin()), c.etat()});
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonAjouter = new JButton("Ajouter");
    private final JButton boutonSupprimer = new JButton("Supprimer");

    DisponibilitesFrame(DisponibiliteService disponibiliteService, Long medecinId) {
        super("Mes disponibilités", true, true, true);
        this.disponibiliteService = disponibiliteService;
        this.medecinId = medecinId;

        LocalDateTime debut = LocalDate.now().plusDays(1).atTime(9, 0);
        champDate = creerChamp(debut, "dd/MM/yyyy");
        champDebut = creerChamp(debut, "HH:mm");
        champFin = creerChamp(debut.plusMinutes(30), "HH:mm");
        construireFenetre();
        actualiser();
    }

    private void construireFenetre() {
        JPanel saisie = new JPanel();
        saisie.add(new JLabel("Date"));
        saisie.add(champDate);
        saisie.add(new JLabel("De"));
        saisie.add(champDebut);
        saisie.add(new JLabel("à"));
        saisie.add(champFin);
        saisie.add(boutonAjouter);

        JPanel boutons = new JPanel();
        boutons.add(boutonActualiser);
        boutons.add(boutonSupprimer);
        boutonActualiser.addActionListener(e -> actualiser());
        boutonAjouter.addActionListener(e -> ajouter());
        boutonSupprimer.addActionListener(e -> supprimer());
        table.surSelection(c -> boutonSupprimer.setEnabled(c != null && !c.reserve()));

        add(saisie, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        setSize(560, 360);
    }

    private JSpinner creerChamp(LocalDateTime valeur, String format) {
        JSpinner champ = new JSpinner(new SpinnerDateModel());
        champ.setEditor(new JSpinner.DateEditor(champ, format));
        champ.setValue(Date.from(valeur.atZone(ZoneId.systemDefault()).toInstant()));
        return champ;
    }

    private LocalDateTime lire(JSpinner champ) {
        return LocalDateTime.ofInstant(((Date) champ.getValue()).toInstant(), ZoneId.systemDefault());
    }

    private void actualiser() {
        TacheFond.executer(this, boutonActualiser,
                () -> disponibiliteService.listerCreneaux(medecinId), table::afficher);
    }

    private void ajouter() {
        LocalDate date = lire(champDate).toLocalDate();
        LocalTime debut = lire(champDebut).toLocalTime().truncatedTo(ChronoUnit.MINUTES);
        LocalTime fin = lire(champFin).toLocalTime().truncatedTo(ChronoUnit.MINUTES);
        lancer(boutonAjouter, () -> disponibiliteService.ajouter(medecinId, date, debut, fin));
    }

    private void supprimer() {
        Creneau creneau = table.getSelection();
        if (JOptionPane.showConfirmDialog(this, "Supprimer le créneau du " + creneau + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            lancer(boutonSupprimer, () -> disponibiliteService.supprimer(medecinId, creneau.id()));
        }
    }

    private void lancer(JButton bouton, Runnable action) {
        TacheFond.executer(this, bouton, () -> {
            action.run();
            return null;
        }, resultat -> actualiser());
    }
}
