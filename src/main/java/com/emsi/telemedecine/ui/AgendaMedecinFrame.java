package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.service.RendezVousResultat;
import com.emsi.telemedecine.service.RendezVousService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Agenda du médecin, par jour ou par semaine. */
class AgendaMedecinFrame extends JInternalFrame {

    private static final String JOUR = "Jour";
    private static final String SEMAINE = "Semaine";

    private final RendezVousService rendezVousService;
    private final Long medecinId;
    private LocalDate dateAffichee = LocalDate.now();

    private final JComboBox<String> listeVues = new JComboBox<>(new String[]{JOUR, SEMAINE});
    private final JLabel labelPeriode = new JLabel();
    private final TableDonnees<RendezVousResultat> table = new TableDonnees<>(
            new String[]{"Jour", "Date", "Heure", "Patient", "Motif", "Statut"},
            "Aucun rendez-vous sur cette période.",
            r -> new Object[]{r.date().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH),
                    DateHelper.format(r.date()), DateHelper.format(r.heure()), r.patient(), r.motif(),
                    LibelleStatut.de(r.statut())});
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonAccepter = new JButton("Accepter");
    private final JButton boutonRefuser = new JButton("Refuser");

    AgendaMedecinFrame(RendezVousService rendezVousService, Long medecinId) {
        super("Mon agenda", true, true, true);
        this.rendezVousService = rendezVousService;
        this.medecinId = medecinId;
        construireFenetre();
        actualiser();
    }

    private void construireFenetre() {
        JButton boutonPrecedent = new JButton("<");
        JButton boutonAujourdhui = new JButton("Aujourd'hui");
        JButton boutonSuivant = new JButton(">");
        boutonPrecedent.addActionListener(e -> changerDate(dateAffichee.minusDays(nombreJours())));
        boutonAujourdhui.addActionListener(e -> changerDate(LocalDate.now()));
        boutonSuivant.addActionListener(e -> changerDate(dateAffichee.plusDays(nombreJours())));
        listeVues.addActionListener(e -> actualiser());

        JPanel navigation = new JPanel();
        navigation.add(listeVues);
        navigation.add(boutonPrecedent);
        navigation.add(boutonAujourdhui);
        navigation.add(boutonSuivant);
        labelPeriode.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // évite un texte coupé
        navigation.add(labelPeriode);

        JPanel boutons = new JPanel();
        boutons.add(boutonActualiser);
        boutons.add(boutonAccepter);
        boutons.add(boutonRefuser);
        boutonActualiser.addActionListener(e -> actualiser());
        boutonAccepter.addActionListener(e -> repondre(boutonAccepter, table.getSelection(), rendezVousService::accepter));
        boutonRefuser.addActionListener(e -> confirmerRefus());
        table.surSelection(r -> {
            boutonAccepter.setEnabled(r != null && r.acceptable());
            boutonRefuser.setEnabled(r != null && r.refusable());
        });

        add(navigation, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        setSize(740, 380);
    }

    private int nombreJours() {
        return SEMAINE.equals(listeVues.getSelectedItem()) ? 7 : 1;
    }

    private void changerDate(LocalDate date) {
        dateAffichee = date;
        actualiser();
    }

    private void actualiser() {
        // La semaine commence le lundi
        LocalDate debut = nombreJours() == 7
                ? dateAffichee.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) : dateAffichee;
        LocalDate fin = debut.plusDays(nombreJours() - 1);
        String periode = nombreJours() == 7
                ? "Du " + DateHelper.format(debut) + " au " + DateHelper.format(fin) : DateHelper.format(debut);
        labelPeriode.setText(periode);

        TacheFond.executer(this, boutonActualiser, () -> rendezVousService.agenda(medecinId, debut, fin),
                rendezVous -> {
                    // Ignore une réponse tardive si la période a changé entre-temps
                    if (periode.equals(labelPeriode.getText())) {
                        table.afficher(rendezVous);
                    }
                });
    }

    private void confirmerRefus() {
        RendezVousResultat rendezVous = table.getSelection();
        if (JOptionPane.showConfirmDialog(this, "Refuser ce rendez-vous ? Le créneau redeviendra libre.",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            repondre(boutonRefuser, rendezVous, rendezVousService::refuser);
        }
    }

    private void repondre(JButton bouton, RendezVousResultat rendezVous, BiConsumer<Long, Long> reponse) {
        TacheFond.executer(this, bouton, () -> {
            reponse.accept(medecinId, rendezVous.id());
            return null;
        }, resultat -> actualiser());
    }
}
