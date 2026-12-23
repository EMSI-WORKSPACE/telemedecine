package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.service.PlaceAttente;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;

/** Salle d'attente actualisée automatiquement, pour le médecin (sa file) ou le patient (sa place). */
class SalleAttenteFrame extends JInternalFrame {

    private static final int DELAI_MS = 5000;

    private final Callable<List<PlaceAttente>> chargement;
    private final Timer minuteur = new Timer(DELAI_MS, e -> actualiser());

    private final TableDonnees<PlaceAttente> table = new TableDonnees<>(
            new String[]{"Position", "Patient", "Médecin", "Heure", "Motif"},
            p -> new Object[]{p.position(), p.patient(), p.medecin(), DateHelper.format(p.heure()), p.motif()});
    private final JLabel labelEtat = new JLabel("Chargement...");
    private final JButton boutonActualiser = new JButton("Actualiser");

    SalleAttenteFrame(Callable<List<PlaceAttente>> chargement) {
        super("Salle d'attente", true, true, true);
        this.chargement = chargement;

        JPanel bas = new JPanel();
        labelEtat.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // évite un texte coupé
        bas.add(labelEtat);
        bas.add(boutonActualiser);
        boutonActualiser.addActionListener(e -> actualiser());
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        setSize(620, 300);

        // Un seul déclenchement, relancé après chaque succès : pas de messages d'erreur en boucle
        minuteur.setRepeats(false);
        actualiser();
    }

    private void actualiser() {
        minuteur.stop();
        TacheFond.executer(this, boutonActualiser, chargement, this::afficher);
    }

    private void afficher(List<PlaceAttente> places) {
        if (isClosed()) {
            return;
        }
        table.afficher(places);
        labelEtat.setText((places.isEmpty() ? "Personne en attente" : places.size() + " en attente")
                + " - mis à jour à " + LocalTime.now().withNano(0));
        minuteur.restart();
    }

    @Override
    public void dispose() {
        minuteur.stop();
        super.dispose();
    }
}
