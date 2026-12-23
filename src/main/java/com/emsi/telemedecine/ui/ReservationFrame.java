package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.enums.TriMedecin;
import com.emsi.telemedecine.service.Creneau;
import com.emsi.telemedecine.service.CriteresMedecin;
import com.emsi.telemedecine.service.DisponibiliteService;
import com.emsi.telemedecine.service.MedecinResultat;
import com.emsi.telemedecine.service.RechercheMedecinService;
import com.emsi.telemedecine.service.RendezVousService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.List;

/** Le patient choisit un médecin, un créneau libre, puis réserve. */
class ReservationFrame extends JInternalFrame {

    private final RechercheMedecinService rechercheMedecinService;
    private final DisponibiliteService disponibiliteService;
    private final RendezVousService rendezVousService;
    private final Long patientId;

    private final JComboBox<MedecinResultat> listeMedecins = new JComboBox<>();
    private final JComboBox<Creneau> listeCreneaux = new JComboBox<>();
    private final JTextField champMotif = new JTextField(26);
    private final JTextField champDescription = new JTextField(26);
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonReserver = new JButton("Réserver");

    ReservationFrame(RechercheMedecinService rechercheMedecinService, DisponibiliteService disponibiliteService,
                     RendezVousService rendezVousService, Long patientId) {
        super("Réserver un rendez-vous", false, true);
        this.rechercheMedecinService = rechercheMedecinService;
        this.disponibiliteService = disponibiliteService;
        this.rendezVousService = rendezVousService;
        this.patientId = patientId;
        construireFenetre();
        chargerMedecins();
    }

    private void construireFenetre() {
        FormulairePanel formulaire = new FormulairePanel();
        formulaire.ajouterLigne("Médecin", listeMedecins);
        formulaire.ajouterLigne("Créneau libre", listeCreneaux);
        formulaire.ajouterLigne("Motif *", champMotif);
        formulaire.ajouterLigne("Description", champDescription);

        JPanel boutons = new JPanel();
        boutons.add(boutonActualiser);
        boutons.add(boutonReserver);
        boutonActualiser.addActionListener(e -> chargerCreneaux());
        boutonReserver.addActionListener(e -> reserver());

        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        pack();
        setSize(520, getHeight());
    }

    private void chargerMedecins() {
        CriteresMedecin tous = new CriteresMedecin("", null, 0, TriMedecin.NOM, true);
        TacheFond.executer(this, boutonActualiser, () -> rechercheMedecinService.rechercher(tous), medecins -> {
            medecins.forEach(listeMedecins::addItem);
            listeMedecins.addActionListener(e -> chargerCreneaux());
            chargerCreneaux();
        });
    }

    private void chargerCreneaux() {
        listeCreneaux.removeAllItems();
        MedecinResultat medecin = (MedecinResultat) listeMedecins.getSelectedItem();
        if (medecin != null) {
            TacheFond.executer(this, boutonActualiser,
                    () -> disponibiliteService.listerCreneauxLibres(medecin.id()),
                    creneaux -> afficherCreneaux(medecin, creneaux));
        }
    }

    private void afficherCreneaux(MedecinResultat medecin, List<Creneau> creneaux) {
        // Ignore une réponse tardive si le patient a déjà choisi un autre médecin
        if (medecin.equals(listeMedecins.getSelectedItem())) {
            listeCreneaux.removeAllItems();
            creneaux.forEach(listeCreneaux::addItem);
        }
    }

    private void reserver() {
        Creneau creneau = (Creneau) listeCreneaux.getSelectedItem();
        if (creneau == null) {
            JOptionPane.showMessageDialog(this, "Aucun créneau libre sélectionné.", "Attention",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String motif = champMotif.getText();
        String description = champDescription.getText();
        TacheFond.executer(this, boutonReserver,
                () -> rendezVousService.reserver(patientId, creneau.id(), motif, description), id -> {
                    champMotif.setText("");
                    champDescription.setText("");
                    chargerCreneaux();
                    JOptionPane.showMessageDialog(this, "Demande envoyée. Le médecin doit la confirmer.",
                            "Réservation", JOptionPane.INFORMATION_MESSAGE);
                });
    }
}
