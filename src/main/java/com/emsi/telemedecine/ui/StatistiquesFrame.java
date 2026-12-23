package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.service.LigneStatistique;
import com.emsi.telemedecine.service.StatistiqueService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Nombre de patients du médecin, par jour d'un mois ou par mois d'une année. */
class StatistiquesFrame extends JInternalFrame {

    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);

    private final StatistiqueService statistiqueService;
    private final Long medecinId;
    private YearMonth moisAffiche = YearMonth.now();

    private final JComboBox<String> listeVues = new JComboBox<>(new String[]{"Par jour", "Par mois"});
    private final JLabel labelPeriode = new JLabel();
    private final TableDonnees<LigneStatistique> table = new TableDonnees<>(
            new String[]{"Période", "Patients différents", "Rendez-vous"}, "Aucune donnée.",
            s -> new Object[]{s.periode(), s.patients(), s.rendezVous()});
    private final JButton boutonActualiser = new JButton("Actualiser");

    StatistiquesFrame(StatistiqueService statistiqueService, Long medecinId) {
        super("Statistiques de patients", true, true, true);
        this.statistiqueService = statistiqueService;
        this.medecinId = medecinId;
        construireFenetre();
        actualiser();
    }

    private void construireFenetre() {
        JButton boutonPrecedent = new JButton("<");
        JButton boutonAujourdhui = new JButton("Aujourd'hui");
        JButton boutonSuivant = new JButton(">");
        boutonPrecedent.addActionListener(e -> changerMois(moisAffiche.minusMonths(parJour() ? 1 : 12)));
        boutonAujourdhui.addActionListener(e -> changerMois(YearMonth.now()));
        boutonSuivant.addActionListener(e -> changerMois(moisAffiche.plusMonths(parJour() ? 1 : 12)));
        listeVues.addActionListener(e -> actualiser());
        boutonActualiser.addActionListener(e -> actualiser());
        labelPeriode.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // évite un texte coupé

        JPanel navigation = new JPanel();
        navigation.add(listeVues);
        navigation.add(boutonPrecedent);
        navigation.add(boutonAujourdhui);
        navigation.add(boutonSuivant);
        navigation.add(labelPeriode);

        JLabel regle = new JLabel("Rendez-vous confirmés, en cours ou terminés, jusqu'à aujourd'hui.");
        regle.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        JPanel bas = new JPanel();
        bas.add(regle);
        bas.add(boutonActualiser);

        add(navigation, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        setSize(600, 420);
    }

    private boolean parJour() {
        return listeVues.getSelectedIndex() == 0;
    }

    private void changerMois(YearMonth mois) {
        moisAffiche = mois;
        actualiser();
    }

    private void actualiser() {
        boolean parJour = parJour();
        YearMonth mois = moisAffiche;
        String periode = parJour ? mois.format(FORMAT_MOIS) : "Année " + mois.getYear();
        labelPeriode.setText(periode);

        TacheFond.executer(this, boutonActualiser,
                () -> parJour ? statistiqueService.parJour(medecinId, mois)
                        : statistiqueService.parMois(medecinId, mois.getYear()),
                lignes -> {
                    // Ignore une réponse tardive si la période a changé entre-temps
                    if (periode.equals(labelPeriode.getText())) {
                        table.afficher(lignes);
                    }
                });
    }
}
