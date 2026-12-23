package com.emsi.telemedecine.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Panneau de formulaire : un libellé et un champ par ligne. */
class FormulairePanel extends JPanel {

    private int ligne = 0;

    FormulairePanel() {
        super(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    }

    void ajouterLigne(String libelle, JComponent champ) {
        JLabel etiquette = new JLabel(libelle);
        etiquette.setLabelFor(champ);
        etiquette.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // évite un texte coupé

        GridBagConstraints position = new GridBagConstraints();
        position.gridy = ligne++;
        position.insets = new Insets(4, 4, 4, 4);
        position.anchor = GridBagConstraints.LINE_START;
        add(etiquette, position);

        position.gridx = 1;
        position.weightx = 1;
        position.fill = GridBagConstraints.HORIZONTAL;
        add(champ, position);
    }
}
