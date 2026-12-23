package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.entity.Patient;
import com.emsi.telemedecine.enums.ChampPatient;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.service.ModificationProfil;
import com.emsi.telemedecine.service.PatientService;

import javax.swing.JButton;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.function.Consumer;

/** Consultation et modification du profil du patient connecté. */
class ProfilPatientFrame extends JInternalFrame {

    private final PatientService patientService;
    private final Long patientId;
    private final Consumer<Patient> apresModification;

    private final JTextField champNom = new JTextField(22);
    private final JTextField champPrenom = new JTextField(22);
    private final JTextField champEmail = new JTextField(22);
    private final JTextField champTelephone = new JTextField(22);
    private final JTextField champDateNaissance = new JTextField(22);
    private final JTextField champAdresse = new JTextField(22);
    private final FormulairePanel formulaire = new FormulairePanel();
    private final JButton boutonEnregistrer = new JButton("Enregistrer");

    ProfilPatientFrame(PatientService patientService, Long patientId, Consumer<Patient> apresModification) {
        super("Mon profil", false, true); // non redimensionnable, fermable
        this.patientService = patientService;
        this.patientId = patientId;
        this.apresModification = apresModification;
        construireFenetre();
        chargerProfil();
    }

    private void construireFenetre() {
        formulaire.ajouterLigne("Nom *", champNom, ChampPatient.NOM);
        formulaire.ajouterLigne("Prénom *", champPrenom, ChampPatient.PRENOM);
        formulaire.ajouterLigne("Email", champEmail, ChampPatient.EMAIL);
        formulaire.ajouterLigne("Téléphone", champTelephone, ChampPatient.TELEPHONE);
        formulaire.ajouterLigne("Date de naissance * (jj/mm/aaaa)", champDateNaissance, ChampPatient.DATE_NAISSANCE);
        formulaire.ajouterLigne("Adresse", champAdresse, ChampPatient.ADRESSE);
        champEmail.setEditable(false); // l'email sert d'identifiant de connexion

        JPanel boutons = new JPanel();
        boutons.add(boutonEnregistrer);
        boutonEnregistrer.addActionListener(e -> enregistrer());
        getRootPane().setDefaultButton(boutonEnregistrer); // touche Entrée

        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        pack();
    }

    private void chargerProfil() {
        TacheFond.executer(this, boutonEnregistrer,
                () -> patientService.chargerProfil(patientId), this::afficher);
    }

    private void afficher(Patient patient) {
        champNom.setText(patient.getNom());
        champPrenom.setText(patient.getPrenom());
        champEmail.setText(patient.getEmail());
        champTelephone.setText(patient.getTelephone());
        champDateNaissance.setText(DateHelper.format(patient.getDateNaissance()));
        champAdresse.setText(patient.getAdresse());
    }

    private void enregistrer() {
        ModificationProfil saisie = new ModificationProfil(champNom.getText(), champPrenom.getText(),
                champTelephone.getText(), champDateNaissance.getText(), champAdresse.getText());
        TacheFond.executer(this, boutonEnregistrer,
                () -> patientService.modifierProfil(patientId, saisie), this::confirmer,
                formulaire::montrerErreur);
    }

    private void confirmer(Patient patient) {
        afficher(patient);
        apresModification.accept(patient);
        JOptionPane.showMessageDialog(this, "Profil enregistré.", "Mon profil",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
