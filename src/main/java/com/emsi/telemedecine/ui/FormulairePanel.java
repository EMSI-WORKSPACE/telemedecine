package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.enums.ChampPatient;
import com.emsi.telemedecine.exception.DonneesInvalidesException;
import com.emsi.telemedecine.exception.EmailDejaUtiliseException;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.HashMap;
import java.util.Map;

/** Panneau de formulaire : un libellé et un champ par ligne. */
class FormulairePanel extends JPanel {

    private final Map<ChampPatient, JComponent> champs = new HashMap<>();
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

    /** Ajoute une ligne et retient le champ, pour y placer le curseur en cas d'erreur. */
    void ajouterLigne(String libelle, JComponent champ, ChampPatient cle) {
        ajouterLigne(libelle, champ);
        champs.put(cle, champ);
    }

    /** Place le curseur dans le champ qui a causé l'erreur, s'il est connu. */
    void montrerErreur(Throwable erreur) {
        ChampPatient cle = null;
        if (erreur instanceof DonneesInvalidesException saisie) {
            cle = saisie.getChamp();
        } else if (erreur instanceof EmailDejaUtiliseException) {
            cle = ChampPatient.EMAIL;
        }
        JComponent champ = champs.get(cle);
        if (champ != null) {
            champ.requestFocusInWindow();
        }
    }
}
