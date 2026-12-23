package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.enums.TriMedecin;
import com.emsi.telemedecine.service.CriteresMedecin;
import com.emsi.telemedecine.service.MedecinResultat;
import com.emsi.telemedecine.service.RechercheMedecinService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/** Recherche de médecins avec filtres et tri. */
class RechercheMedecinFrame extends JInternalFrame {

    private static final String TOUTES = "Toutes";

    private final RechercheMedecinService rechercheMedecinService;

    private final JTextField champNom = new JTextField(14);
    private final JComboBox<String> listeSpecialites = new JComboBox<>(new String[]{TOUTES});
    private final JSpinner champExperience = new JSpinner(new SpinnerNumberModel(0, 0, 70, 1));
    private final JComboBox<TriMedecin> listeTris = new JComboBox<>(TriMedecin.values());
    private final JCheckBox caseDecroissant = new JCheckBox("Décroissant");
    private final JButton boutonRechercher = new JButton("Rechercher");
    private final JLabel labelNombre = new JLabel(" ");

    private final DefaultTableModel modeleTable = new DefaultTableModel(
            new String[]{"Nom", "Prénom", "Spécialité", "Expérience (ans)", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };

    RechercheMedecinFrame(RechercheMedecinService rechercheMedecinService) {
        super("Rechercher un médecin", true, true, true); // redimensionnable, fermable, agrandissable
        this.rechercheMedecinService = rechercheMedecinService;
        construireFenetre();
        chargerSpecialites();
    }

    private void construireFenetre() {
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtres.add(new JLabel("Nom"));
        filtres.add(champNom);
        filtres.add(new JLabel("Spécialité"));
        filtres.add(listeSpecialites);
        filtres.add(new JLabel("Expérience min."));
        filtres.add(champExperience);

        JPanel tri = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tri.add(new JLabel("Trier par"));
        tri.add(listeTris);
        tri.add(caseDecroissant);
        tri.add(boutonRechercher);

        JPanel criteres = new JPanel(new GridLayout(2, 1));
        criteres.add(filtres);
        criteres.add(tri);

        JTable table = new JTable(modeleTable);
        table.getColumnModel().getColumn(4).setPreferredWidth(260);
        labelNombre.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        add(criteres, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(labelNombre, BorderLayout.SOUTH);

        boutonRechercher.addActionListener(e -> rechercher());
        getRootPane().setDefaultButton(boutonRechercher);
        setSize(760, 380);
    }

    // Remplit la liste des spécialités puis lance une première recherche
    private void chargerSpecialites() {
        TacheFond.executer(this, boutonRechercher, rechercheMedecinService::listerSpecialites, specialites -> {
            specialites.forEach(listeSpecialites::addItem);
            rechercher();
        });
    }

    private void rechercher() {
        // Index 0 = « Toutes » : pas de filtre
        String specialite = listeSpecialites.getSelectedIndex() <= 0
                ? null : (String) listeSpecialites.getSelectedItem();
        CriteresMedecin criteres = new CriteresMedecin(champNom.getText(), specialite,
                (Integer) champExperience.getValue(), (TriMedecin) listeTris.getSelectedItem(),
                !caseDecroissant.isSelected());
        TacheFond.executer(this, boutonRechercher,
                () -> rechercheMedecinService.rechercher(criteres), this::afficher);
    }

    private void afficher(List<MedecinResultat> medecins) {
        modeleTable.setRowCount(0);
        for (MedecinResultat medecin : medecins) {
            modeleTable.addRow(new Object[]{medecin.nom(), medecin.prenom(), medecin.specialite(),
                    medecin.anneesExperience(), medecin.description()});
        }
        labelNombre.setText(medecins.isEmpty()
                ? "Aucun médecin trouvé." : medecins.size() + " médecin(s) trouvé(s).");
    }
}
