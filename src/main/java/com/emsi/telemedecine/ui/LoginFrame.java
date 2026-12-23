package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.exception.ConnexionException;
import com.emsi.telemedecine.service.AuthService;
import com.emsi.telemedecine.service.PatientService;
import com.emsi.telemedecine.service.SessionService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.Locale;

/** Fenêtre de connexion, première fenêtre de l'application. */
@Component
@Lazy // créée seulement à l'affichage : les tests Spring n'ont pas besoin d'écran
public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final PatientService patientService;
    private final SessionService sessionService;
    private final ObjectProvider<MainFrame> mainFrame;

    private final JTextField champEmail = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JButton boutonConnexion = new JButton("Se connecter");
    private final JButton boutonInscription = new JButton("Créer un compte patient");

    // ObjectProvider évite la dépendance circulaire LoginFrame <-> MainFrame
    public LoginFrame(AuthService authService, PatientService patientService,
                      SessionService sessionService, ObjectProvider<MainFrame> mainFrame) {
        super("Télémédecine - Connexion");
        this.authService = authService;
        this.patientService = patientService;
        this.sessionService = sessionService;
        this.mainFrame = mainFrame;
        construireFenetre();
    }

    private void construireFenetre() {
        FormulairePanel formulaire = new FormulairePanel();
        formulaire.ajouterLigne("Email", champEmail);
        formulaire.ajouterLigne("Mot de passe", champMotDePasse);

        JPanel boutons = new JPanel();
        boutons.add(boutonInscription);
        boutons.add(boutonConnexion);

        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);

        boutonConnexion.addActionListener(e -> seConnecter());
        boutonInscription.addActionListener(e -> ouvrirInscription());
        getRootPane().setDefaultButton(boutonConnexion); // touche Entrée

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    /** Affiche la fenêtre avec des champs vides. */
    public void ouvrir() {
        champEmail.setText("");
        champMotDePasse.setText("");
        setVisible(true);
        champEmail.requestFocusInWindow();
    }

    private void seConnecter() {
        // Les emails sont enregistrés en minuscules
        String email = champEmail.getText().trim().toLowerCase(Locale.ROOT);
        String motDePasse = new String(champMotDePasse.getPassword());
        TacheFond.executer(this, boutonConnexion, () -> verifierIdentifiants(email, motDePasse), this::ouvrirMenu);
    }

    // Transforme les erreurs d'AuthService en exception affichable
    private User verifierIdentifiants(String email, String motDePasse) {
        try {
            return authService.login(email, motDePasse);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ConnexionException(e.getMessage());
        }
    }

    private void ouvrirMenu(User utilisateur) {
        sessionService.connecter(utilisateur);
        setVisible(false);
        mainFrame.getObject().ouvrir();
    }

    private void ouvrirInscription() {
        InscriptionDialog dialogue = new InscriptionDialog(this, patientService);
        dialogue.setVisible(true); // bloque jusqu'à la fermeture du dialogue
        if (dialogue.getEmailInscrit() != null) {
            champEmail.setText(dialogue.getEmailInscrit());
            champMotDePasse.setText("");
            champMotDePasse.requestFocusInWindow();
        }
    }
}
