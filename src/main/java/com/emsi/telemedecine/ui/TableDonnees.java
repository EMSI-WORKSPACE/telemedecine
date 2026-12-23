package com.emsi.telemedecine.ui;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Table en lecture seule qui garde l'objet affiché sur chaque ligne. */
class TableDonnees<T> extends JTable {

    private final DefaultTableModel modele;
    private final String messageVide;
    private final Function<T, Object[]> versLigne;
    private List<T> donnees; // null tant que rien n'est chargé
    private Consumer<T> actionSelection = selection -> { };

    TableDonnees(String[] colonnes, String messageVide, Function<T, Object[]> versLigne) {
        this.modele = new DefaultTableModel(colonnes, 0);
        this.messageVide = messageVide;
        this.versLigne = versLigne;
        setModel(modele);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true); // laisse la place d'afficher le message de liste vide
        getSelectionModel().addListSelectionListener(e -> actionSelection.accept(getSelection()));
    }

    void afficher(List<T> nouvellesDonnees) {
        donnees = nouvellesDonnees;
        modele.setRowCount(0);
        donnees.forEach(donnee -> modele.addRow(versLigne.apply(donnee)));
        actionSelection.accept(null); // plus aucune ligne sélectionnée
        repaint();
    }

    /** Objet sélectionné, ou null. */
    T getSelection() {
        int ligne = getSelectedRow();
        return donnees == null || ligne < 0 || ligne >= donnees.size() ? null : donnees.get(ligne);
    }

    /** Action appelée à chaque changement de sélection, avec null si rien n'est sélectionné. */
    void surSelection(Consumer<T> action) {
        actionSelection = action;
        action.accept(getSelection());
    }

    void surDoubleClic(Consumer<T> action) {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && rowAtPoint(e.getPoint()) >= 0 && getSelection() != null) {
                    action.accept(getSelection());
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (donnees != null && donnees.isEmpty()) {
            g.setColor(getForeground());
            g.drawString(messageVide, 12, 24);
        }
    }

    @Override
    public boolean isCellEditable(int ligne, int colonne) {
        return false;
    }
}
