package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.service.InscriptionPatient;
import com.emsi.telemedecine.service.PatientService;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;

/** Formulaire de création d'un compte patient. */
class InscriptionDialog extends JDialog {

    private final PatientService patientService;

    private final JTextField champNom = new JTextField(22);
    private final JTextField champPrenom = new JTextField(22);
    private final JTextField champEmail = new JTextField(22);
    private final JTextField champTelephone = new JTextField(22);
    private final JTextField champDateNaissance = new JTextField(22);
    private final JTextField champAdresse = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JPasswordField champConfirmation = new JPasswordField(22);
    private final JButton boutonInscrire = new JButton("S'inscrire");
    private final JButton boutonAnnuler = new JButton("Annuler");

    private String emailInscrit;

    InscriptionDialog(JFrame parent, PatientService patientService) {
        super(parent, "Inscription patient", true);
        this.patientService = patientService;
        construireFenetre();
    }

    private void construireFenetre() {
        FormulairePanel formulaire = new FormulairePanel();
        formulaire.ajouterLigne("Nom *", champNom);
        formulaire.ajouterLigne("Prénom *", champPrenom);
        formulaire.ajouterLigne("Email *", champEmail);
        formulaire.ajouterLigne("Téléphone", champTelephone);
        formulaire.ajouterLigne("Date de naissance * (jj/mm/aaaa)", champDateNaissance);
        formulaire.ajouterLigne("Adresse", champAdresse);
        formulaire.ajouterLigne("Mot de passe *", champMotDePasse);
        formulaire.ajouterLigne("Confirmation *", champConfirmation);

        JPanel boutons = new JPanel();
        boutons.add(boutonAnnuler);
        boutons.add(boutonInscrire);

        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);

        boutonInscrire.addActionListener(e -> inscrire());
        boutonAnnuler.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(boutonInscrire);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(getParent());
    }

    private void inscrire() {
        InscriptionPatient saisie = new InscriptionPatient(
                champNom.getText(), champPrenom.getText(), champEmail.getText(),
                champTelephone.getText(), champDateNaissance.getText(), champAdresse.getText(),
                new String(champMotDePasse.getPassword()), new String(champConfirmation.getPassword()));
        TacheFond.executer(this, boutonInscrire, () -> patientService.inscrire(saisie), this::terminer);
    }

    private void terminer(Patient patient) {
        emailInscrit = patient.getEmail();
        JOptionPane.showMessageDialog(this, "Compte créé. Vous pouvez vous connecter.",
                "Inscription", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    /** Email du nouveau compte, ou null si l'inscription est annulée. */
    String getEmailInscrit() {
        return emailInscrit;
    }
}
