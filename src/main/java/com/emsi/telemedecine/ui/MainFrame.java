package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.service.AuthService;
import com.emsi.telemedecine.service.PatientService;
import com.emsi.telemedecine.service.RechercheMedecinService;
import com.emsi.telemedecine.service.SessionService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import java.beans.PropertyVetoException;

/**
 * Menu principal : affiche les actions selon le rôle de l'utilisateur connecté.
 *
 * @author bilal
 */
@Component
@Lazy // créée seulement à l'affichage : les tests Spring n'ont pas besoin d'écran
public class MainFrame extends JFrame {

    private final AuthService authService;
    private final SessionService sessionService;
    private final PatientService patientService;
    private final RechercheMedecinService rechercheMedecinService;
    private final ObjectProvider<LoginFrame> loginFrame;

    private final JDesktopPane bureau = new JDesktopPane();

    public MainFrame(AuthService authService, SessionService sessionService, PatientService patientService,
                     RechercheMedecinService rechercheMedecinService, ObjectProvider<LoginFrame> loginFrame) {
        this.authService = authService;
        this.sessionService = sessionService;
        this.patientService = patientService;
        this.rechercheMedecinService = rechercheMedecinService;
        this.loginFrame = loginFrame;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(bureau);
        setSize(900, 600);
        setLocationRelativeTo(null);
    }

    /** Prépare le menu de l'utilisateur connecté puis affiche la fenêtre. */
    public void ouvrir() {
        User utilisateur = sessionService.getUtilisateur();
        setJMenuBar(creerMenu(utilisateur));
        afficherTitre(utilisateur);
        setVisible(true);
    }

    private JMenuBar creerMenu(User utilisateur) {
        JMenuBar barre = new JMenuBar();

        if (authService.aLeRole(utilisateur, Role.PATIENT)) {
            JMenu menuPatient = new JMenu("Patient");
            ajouterAction(menuPatient, "Mon profil", this::ouvrirProfil);
            ajouterAction(menuPatient, "Rechercher un médecin", this::ouvrirRecherche);
            barre.add(menuPatient);
        }
        // Les menus Médecin et Administrateur seront ajoutés ici

        JMenu menuCompte = new JMenu("Compte");
        ajouterAction(menuCompte, "Déconnexion", this::seDeconnecter);
        ajouterAction(menuCompte, "Quitter", () -> System.exit(0));
        barre.add(menuCompte);
        return barre;
    }

    private void ajouterAction(JMenu menu, String libelle, Runnable action) {
        JMenuItem element = new JMenuItem(libelle);
        element.addActionListener(e -> action.run());
        menu.add(element);
    }

    private void afficherTitre(User utilisateur) {
        setTitle("Télémédecine - " + StringHelper.fullName(utilisateur.getPrenom(), utilisateur.getNom())
                + " (" + utilisateur.getRole() + ")");
    }

    private void ouvrirProfil() {
        if (!estDejaOuverte(ProfilPatientFrame.class)) {
            Long patientId = sessionService.getUtilisateur().getId();
            afficherFenetre(new ProfilPatientFrame(patientService, patientId, patient -> {
                sessionService.actualiser(patient);
                if (sessionService.estConnecte()) {
                    afficherTitre(sessionService.getUtilisateur());
                }
            }));
        }
    }

    private void ouvrirRecherche() {
        if (!estDejaOuverte(RechercheMedecinFrame.class)) {
            afficherFenetre(new RechercheMedecinFrame(rechercheMedecinService));
        }
    }

    // Si la fenêtre existe déjà, on la remet au premier plan
    private boolean estDejaOuverte(Class<? extends JInternalFrame> type) {
        for (JInternalFrame fenetre : bureau.getAllFrames()) {
            if (type.isInstance(fenetre)) {
                activer(fenetre);
                return true;
            }
        }
        return false;
    }

    private void afficherFenetre(JInternalFrame fenetre) {
        int decalage = 30 * bureau.getAllFrames().length;
        fenetre.setLocation(20 + decalage, 20 + decalage);
        bureau.add(fenetre);
        fenetre.setVisible(true);
        activer(fenetre);
    }

    private void activer(JInternalFrame fenetre) {
        try {
            fenetre.setSelected(true);
        } catch (PropertyVetoException e) {
            fenetre.toFront(); // sélection refusée : on l'affiche seulement devant
        }
    }

    private void seDeconnecter() {
        sessionService.deconnecter();
        for (JInternalFrame fenetre : bureau.getAllFrames()) {
            fenetre.dispose();
        }
        setVisible(false);
        loginFrame.getObject().ouvrir();
    }
}
