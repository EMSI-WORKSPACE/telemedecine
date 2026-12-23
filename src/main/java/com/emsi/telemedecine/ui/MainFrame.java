package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.medigest.MediGestUi;
import com.emsi.telemedecine.service.AuthService;
import com.emsi.telemedecine.service.DisponibiliteService;
import com.emsi.telemedecine.service.PatientService;
import com.emsi.telemedecine.service.RechercheMedecinService;
import com.emsi.telemedecine.service.RendezVousService;
import com.emsi.telemedecine.service.SalleAttenteService;
import com.emsi.telemedecine.service.SessionService;
import com.emsi.telemedecine.service.StatistiqueService;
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
import java.util.function.Supplier;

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
    private final DisponibiliteService disponibiliteService;
    private final RendezVousService rendezVousService;
    private final SalleAttenteService salleAttenteService;
    private final StatistiqueService statistiqueService;
    private final ObjectProvider<LoginFrame> loginFrame;
    private final MediGestUi mediGestUi;

    private final JDesktopPane bureau = new JDesktopPane();

    public MainFrame(AuthService authService, SessionService sessionService, PatientService patientService,
                     RechercheMedecinService rechercheMedecinService, DisponibiliteService disponibiliteService,
                     RendezVousService rendezVousService, SalleAttenteService salleAttenteService,
                     StatistiqueService statistiqueService, ObjectProvider<LoginFrame> loginFrame,
                     MediGestUi mediGestUi) {
        this.authService = authService;
        this.sessionService = sessionService;
        this.patientService = patientService;
        this.rechercheMedecinService = rechercheMedecinService;
        this.disponibiliteService = disponibiliteService;
        this.rendezVousService = rendezVousService;
        this.salleAttenteService = salleAttenteService;
        this.statistiqueService = statistiqueService;
        this.loginFrame = loginFrame;
        this.mediGestUi = mediGestUi;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(bureau);
        setSize(1100, 750);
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
            ajouterAction(menuPatient, "Réserver un rendez-vous", this::ouvrirReservation);
            ajouterAction(menuPatient, "Mes rendez-vous", this::ouvrirMesRendezVous);
            ajouterAction(menuPatient, "Salle d'attente", this::ouvrirSalleAttentePatient);
            barre.add(menuPatient);
        }
        if (authService.aLeRole(utilisateur, Role.MEDECIN)) {
            JMenu menuMedecin = new JMenu("Médecin");
            ajouterAction(menuMedecin, "Mon agenda", this::ouvrirAgenda);
            ajouterAction(menuMedecin, "Mes disponibilités", this::ouvrirDisponibilites);
            ajouterAction(menuMedecin, "Salle d'attente", this::ouvrirSalleAttenteMedecin);
            ajouterAction(menuMedecin, "Statistiques", this::ouvrirStatistiques);
            barre.add(menuMedecin);
        }
        mediGestUi.install(bureau, barre, utilisateur);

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

    private Long idUtilisateur() {
        return sessionService.getUtilisateur().getId();
    }

    private void ouvrirProfil() {
        ouvrirFenetre(ProfilPatientFrame.class, () -> new ProfilPatientFrame(patientService, idUtilisateur(), patient -> {
            sessionService.actualiser(patient);
            if (sessionService.estConnecte()) {
                afficherTitre(sessionService.getUtilisateur());
            }
        }));
    }

    private void ouvrirRecherche() {
        ouvrirFenetre(RechercheMedecinFrame.class, () -> new RechercheMedecinFrame(rechercheMedecinService,
                medecin -> ouvrirReservation().choisirMedecin(medecin.id())));
    }

    private ReservationFrame ouvrirReservation() {
        return ouvrirFenetre(ReservationFrame.class, () -> new ReservationFrame(rechercheMedecinService,
                disponibiliteService, rendezVousService, idUtilisateur()));
    }

    private void ouvrirMesRendezVous() {
        ouvrirFenetre(MesRendezVousFrame.class, () -> new MesRendezVousFrame(rendezVousService,
                disponibiliteService, salleAttenteService, idUtilisateur()));
    }

    private void ouvrirSalleAttentePatient() {
        Long patientId = idUtilisateur();
        ouvrirFenetre(SalleAttenteFrame.class,
                () -> new SalleAttenteFrame(() -> salleAttenteService.placesDuPatient(patientId)));
    }

    private void ouvrirAgenda() {
        ouvrirFenetre(AgendaMedecinFrame.class, () -> new AgendaMedecinFrame(rendezVousService, idUtilisateur()));
    }

    private void ouvrirDisponibilites() {
        ouvrirFenetre(DisponibilitesFrame.class,
                () -> new DisponibilitesFrame(disponibiliteService, idUtilisateur()));
    }

    private void ouvrirStatistiques() {
        ouvrirFenetre(StatistiquesFrame.class, () -> new StatistiquesFrame(statistiqueService, idUtilisateur()));
    }

    private void ouvrirSalleAttenteMedecin() {
        Long medecinId = idUtilisateur();
        ouvrirFenetre(SalleAttenteFrame.class,
                () -> new SalleAttenteFrame(() -> salleAttenteService.fileDuMedecin(medecinId)));
    }

    // Si la fenêtre existe déjà, on la remet au premier plan au lieu d'en créer une autre
    private <T extends JInternalFrame> T ouvrirFenetre(Class<T> type, Supplier<T> creation) {
        for (JInternalFrame fenetre : bureau.getAllFrames()) {
            if (type.isInstance(fenetre)) {
                activer(fenetre);
                return type.cast(fenetre);
            }
        }
        T fenetre = creation.get();
        int decalage = 30 * bureau.getAllFrames().length;
        fenetre.setLocation(20 + decalage, 20 + decalage);
        bureau.add(fenetre);
        fenetre.setVisible(true);
        activer(fenetre);
        return fenetre;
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
