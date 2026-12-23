package com.emsi.telemedecine.ui;

import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.util.List;
import java.util.function.Function;

/** Table en lecture seule qui garde l'objet affiché sur chaque ligne. */
class TableDonnees<T> extends JTable {

    private final DefaultTableModel modele;
    private final Function<T, Object[]> versLigne;
    private List<T> donnees = List.of();

    TableDonnees(String[] colonnes, Function<T, Object[]> versLigne) {
        this.modele = new DefaultTableModel(colonnes, 0);
        this.versLigne = versLigne;
        setModel(modele);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    void afficher(List<T> nouvellesDonnees) {
        donnees = nouvellesDonnees;
        modele.setRowCount(0);
        donnees.forEach(donnee -> modele.addRow(versLigne.apply(donnee)));
    }

    /** Objet sélectionné, ou null (avec un message) si aucune ligne n'est choisie. */
    T lireSelection() {
        if (getSelectedRow() < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une ligne.", "Attention",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return donnees.get(getSelectedRow());
    }

    @Override
    public boolean isCellEditable(int ligne, int colonne) {
        return false;
    }
}
