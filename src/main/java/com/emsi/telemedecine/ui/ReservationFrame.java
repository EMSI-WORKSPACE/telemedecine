package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.enums.TriMedecin;
import com.emsi.telemedecine.exception.CreneauIndisponibleException;
import com.emsi.telemedecine.service.Creneau;
import com.emsi.telemedecine.service.CriteresMedecin;
import com.emsi.telemedecine.service.DisponibiliteService;
import com.emsi.telemedecine.service.MedecinResultat;
import com.emsi.telemedecine.service.RechercheMedecinService;
import com.emsi.telemedecine.service.RendezVousService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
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
    private final JLabel labelCreneaux = new JLabel(" ");
    private final JTextField champMotif = new JTextField(26);
    private final JTextField champDescription = new JTextField(26);
    private final JButton boutonActualiser = new JButton("Actualiser");
    private final JButton boutonReserver = new JButton("Réserver");

    private Long medecinVoulu; // médecin choisi depuis la recherche, sinon null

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
        formulaire.ajouterLigne("", labelCreneaux);
        formulaire.ajouterLigne("Motif *", champMotif);
        formulaire.ajouterLigne("Description", champDescription);

        JPanel boutons = new JPanel();
        boutons.add(boutonActualiser);
        boutons.add(boutonReserver);
        boutonActualiser.addActionListener(e -> chargerCreneaux());
        boutonReserver.addActionListener(e -> reserver());
        boutonReserver.setEnabled(false); // actif quand un créneau est choisi
        getRootPane().setDefaultButton(boutonReserver); // touche Entrée

        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        pack();
        setSize(520, getHeight());
    }

    private void chargerMedecins() {
        CriteresMedecin tous = new CriteresMedecin("", null, 0, TriMedecin.NOM, true);
        TacheFond.executer(this, boutonActualiser, () -> rechercheMedecinService.rechercher(tous), medecins -> {
            medecins.forEach(listeMedecins::addItem);
            selectionnerMedecinVoulu();
            listeMedecins.addActionListener(e -> chargerCreneaux());
            chargerCreneaux();
        });
    }

    /** Présélectionne un médecin, même si la liste n'est pas encore chargée. */
    void choisirMedecin(Long medecinId) {
        medecinVoulu = medecinId;
        selectionnerMedecinVoulu();
    }

    private void selectionnerMedecinVoulu() {
        for (int i = 0; i < listeMedecins.getItemCount(); i++) {
            if (listeMedecins.getItemAt(i).id().equals(medecinVoulu)) {
                listeMedecins.setSelectedIndex(i);
            }
        }
    }

    private void chargerCreneaux() {
        listeCreneaux.removeAllItems();
        boutonReserver.setEnabled(false);
        MedecinResultat medecin = (MedecinResultat) listeMedecins.getSelectedItem();
        labelCreneaux.setText(medecin == null ? "Aucun médecin disponible." : "Chargement...");
        if (medecin != null) {
            TacheFond.executer(this, boutonActualiser,
                    () -> disponibiliteService.listerCreneauxLibres(medecin.id()),
                    creneaux -> afficherCreneaux(medecin, creneaux),
                    erreur -> labelCreneaux.setText("Chargement impossible. Cliquez sur Actualiser."));
        }
    }

    private void afficherCreneaux(MedecinResultat medecin, List<Creneau> creneaux) {
        // Ignore une réponse tardive si le patient a déjà choisi un autre médecin
        if (medecin.equals(listeMedecins.getSelectedItem())) {
            listeCreneaux.removeAllItems();
            creneaux.forEach(listeCreneaux::addItem);
            boutonReserver.setEnabled(!creneaux.isEmpty());
            labelCreneaux.setText(creneaux.isEmpty()
                    ? "Aucun créneau libre pour ce médecin." : creneaux.size() + " créneau(x) libre(s).");
        }
    }

    private void reserver() {
        Creneau creneau = (Creneau) listeCreneaux.getSelectedItem();
        String motif = champMotif.getText();
        String description = champDescription.getText();
        TacheFond.executer(this, boutonReserver,
                () -> rendezVousService.reserver(patientId, creneau.id(), motif, description), id -> {
                    champMotif.setText("");
                    champDescription.setText("");
                    chargerCreneaux();
                    JOptionPane.showMessageDialog(this, "Demande envoyée. Le médecin doit la confirmer.",
                            "Réservation", JOptionPane.INFORMATION_MESSAGE);
                }, this::reagirErreur);
    }

    // Créneau pris entre-temps : on recharge la liste. Sinon, le motif est à corriger.
    private void reagirErreur(Throwable erreur) {
        if (erreur instanceof CreneauIndisponibleException) {
            chargerCreneaux();
        } else {
            champMotif.requestFocusInWindow();
        }
    }
}
