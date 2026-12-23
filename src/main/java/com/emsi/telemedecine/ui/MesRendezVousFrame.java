package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.service.Creneau;
import com.emsi.telemedecine.service.DisponibiliteService;
import com.emsi.telemedecine.service.RendezVousResultat;
import com.emsi.telemedecine.service.RendezVousService;
import com.emsi.telemedecine.service.SalleAttenteService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.List;
import java.util.function.Consumer;

/** Rendez-vous du patient : modification, annulation et arrivée en salle d'attente. */
class MesRendezVousFrame extends JInternalFrame {

    private final RendezVousService rendezVousService;
    private final DisponibiliteService disponibiliteService;
    private final SalleAttenteService salleAttenteService;
    private final Long patientId;

    private final TableDonnees<RendezVousResultat> table = new TableDonnees<>(
            new String[]{"Date", "Heure", "Médecin", "Motif", "Statut"}, "Vous n'avez aucun rendez-vous.",
            r -> new Object[]{DateHelper.format(r.date()), DateHelper.format(r.heure()), r.medecin(),
                    r.motif(), LibelleStatut.de(r.statut())});
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonModifier = new JButton("Modifier");
    private final JButton boutonAnnuler = new JButton("Annuler le rendez-vous");
    private final JButton boutonPresence = new JButton("Je suis présent");

    MesRendezVousFrame(RendezVousService rendezVousService, DisponibiliteService disponibiliteService,
                       SalleAttenteService salleAttenteService, Long patientId) {
        super("Mes rendez-vous", true, true, true);
        this.rendezVousService = rendezVousService;
        this.disponibiliteService = disponibiliteService;
        this.salleAttenteService = salleAttenteService;
        this.patientId = patientId;
        construireFenetre();
        actualiser();
    }

    private void construireFenetre() {
        JPanel boutons = new JPanel();
        boutons.add(boutonActualiser);
        boutons.add(boutonModifier);
        boutons.add(boutonAnnuler);
        boutons.add(boutonPresence);
        boutonActualiser.addActionListener(e -> actualiser());
        boutonModifier.addActionListener(e -> preparerModification());
        boutonAnnuler.addActionListener(e -> annuler());
        boutonPresence.addActionListener(e -> signalerPresence());

        table.surSelection(r -> {
            boutonModifier.setEnabled(r != null && r.modifiable());
            boutonAnnuler.setEnabled(r != null && r.modifiable());
            boutonPresence.setEnabled(r != null && r.presencePossible());
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        setSize(700, 340);
    }

    private void actualiser() {
        TacheFond.executer(this, boutonActualiser,
                () -> rendezVousService.listerPourPatient(patientId), table::afficher);
    }

    // Charge les créneaux libres du médecin avant d'ouvrir le formulaire
    private void preparerModification() {
        RendezVousResultat rendezVous = table.getSelection();
        TacheFond.executer(this, boutonModifier,
                    () -> disponibiliteService.listerCreneauxLibres(rendezVous.medecinId()),
                    creneaux -> modifier(rendezVous, creneaux));
    }

    private void modifier(RendezVousResultat rendezVous, List<Creneau> creneaux) {
        JComboBox<Object> listeCreneaux = new JComboBox<>();
        listeCreneaux.addItem("Garder le créneau actuel");
        creneaux.forEach(listeCreneaux::addItem);
        JTextField champMotif = new JTextField(rendezVous.motif(), 26);
        JTextField champDescription = new JTextField(rendezVous.description(), 26);

        FormulairePanel formulaire = new FormulairePanel();
        formulaire.ajouterLigne("Créneau", listeCreneaux);
        formulaire.ajouterLigne("Motif *", champMotif);
        formulaire.ajouterLigne("Description", champDescription);
        ouvrirFormulaire(formulaire, rendezVous, listeCreneaux, champMotif, champDescription);
    }

    // Se rouvre avec les mêmes champs en cas d'erreur : la saisie n'est pas perdue
    private void ouvrirFormulaire(FormulairePanel formulaire, RendezVousResultat rendezVous,
                                  JComboBox<Object> listeCreneaux, JTextField champMotif, JTextField champDescription) {
        int choix = JOptionPane.showConfirmDialog(this, formulaire, "Modifier le rendez-vous",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }

        Long creneauId = listeCreneaux.getSelectedItem() instanceof Creneau creneau ? creneau.id() : null;
        String motif = champMotif.getText();
        String description = champDescription.getText();
        lancer(boutonModifier, "Rendez-vous modifié.",
                () -> rendezVousService.modifier(patientId, rendezVous.id(), creneauId, motif, description),
                erreur -> ouvrirFormulaire(formulaire, rendezVous, listeCreneaux, champMotif, champDescription));
    }

    private void annuler() {
        RendezVousResultat rendezVous = table.getSelection();
        if (JOptionPane.showConfirmDialog(this, "Annuler ce rendez-vous ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            lancer(boutonAnnuler, "Rendez-vous annulé.",
                    () -> rendezVousService.annuler(patientId, rendezVous.id()));
        }
    }

    private void signalerPresence() {
        RendezVousResultat rendezVous = table.getSelection();
        lancer(boutonPresence, "Présence signalée. Ouvrez la salle d'attente pour voir votre position.",
                    () -> salleAttenteService.signalerPresence(patientId, rendezVous.id()));
    }

    // Exécute l'action, recharge la table puis affiche le message
    private void lancer(JButton bouton, String message, Runnable action) {
        lancer(bouton, message, action, erreur -> { });
    }

    private void lancer(JButton bouton, String message, Runnable action, Consumer<Throwable> apresErreur) {
        TacheFond.executer(this, bouton, () -> {
            action.run();
            return message;
        }, texte -> {
            actualiser();
            JOptionPane.showMessageDialog(this, texte, "Mes rendez-vous", JOptionPane.INFORMATION_MESSAGE);
        }, apresErreur);
    }
}
