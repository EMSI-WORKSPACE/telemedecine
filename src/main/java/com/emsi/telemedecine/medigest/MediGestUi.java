package com.emsi.telemedecine.medigest;

import com.emsi.telemedecine.entity.User;
import com.emsi.telemedecine.enums.ModePaiement;
import com.emsi.telemedecine.enums.Role;
import com.emsi.telemedecine.enums.StatutMedecin;
import org.springframework.stereotype.Component;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class MediGestUi {
    private final AdminService admin;
    private final ConsultationService consult;
    private final FacturationService factures;
    private JDesktopPane desktop;

    public MediGestUi(AdminService admin, ConsultationService consult, FacturationService factures) {
        this.admin = admin;
        this.consult = consult;
        this.factures = factures;
    }

    /** Adds the menu matching the connected user's role. */
    public void install(JDesktopPane pane, JMenuBar bar, User user) {
        desktop = pane;
        if (user.getRole() == Role.ADMIN) {
            JMenu menu = new JMenu("Administration");
            item(menu, "Comptes utilisateurs", this::comptes);
            item(menu, "Paiements et impayés", this::paiements);
            item(menu, "Chiffre d'affaires", this::statistiques);
            bar.add(menu);
        } else if (user.getRole() == Role.MEDECIN) {
            JMenu menu = new JMenu("Consultations");
            item(menu, "Consultation et ordonnance", () -> consultation(user.getId()));
            item(menu, "Historique patient", this::historique);
            bar.add(menu);
        }
    }

    private void comptes() {
        DefaultTableModel m = model("ID", "Nom", "Prénom", "Email", "Téléphone", "Rôle", "Actif", "Statut");
        JTable table = new JTable(m);
        JTextField nom = new JTextField(), prenom = new JTextField(), email = new JTextField(),
                tel = new JTextField(), ordre = new JTextField();
        JPasswordField mdp = new JPasswordField();
        JComboBox<String> role = new JComboBox<>(new String[]{"PATIENT", "MEDECIN", "ADMIN"});
        JComboBox<Choix> spec = new JComboBox<>(admin.specialites().toArray(new Choix[0]));
        Runnable charger = () -> fill(m, admin.lister());
        JTextField recherche = new JTextField();
        TableRowSorter<DefaultTableModel> tri = new TableRowSorter<>(m);
        table.setRowSorter(tri);
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
            private void filtrer() {
                tri.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(recherche.getText().trim())));
            }
        });
        JButton creer = button("Créer le compte", () -> {
            Choix s = (Choix) spec.getSelectedItem();
            admin.creer((String) role.getSelectedItem(), nom.getText(), prenom.getText(), email.getText(),
                    tel.getText(), new String(mdp.getPassword()), ordre.getText(), s == null ? null : s.id());
            charger.run();
            info("Compte créé.");
        });
        JButton modifier = button("Modifier", () -> {
            admin.modifier(selected(table), nom.getText(), prenom.getText(), email.getText(), tel.getText());
            charger.run();
            info("Compte modifié.");
        });
        JButton actif = button("Activer / Désactiver", () -> {
            Long id = selected(table);
            if (!confirm("Changer l'état de ce compte ?")) return;
            admin.basculerActif(id);
            charger.run();
        });
        JButton valider = button("Valider médecin", () -> {
            admin.statutMedecin(selected(table), StatutMedecin.VALIDE);
            charger.run();
            info("Médecin validé.");
        });
        JButton refuser = button("Refuser médecin", () -> {
            Long id = selected(table);
            if (!confirm("Refuser ce médecin ?")) return;
            admin.statutMedecin(id, StatutMedecin.REFUSE);
            charger.run();
        });
        JButton nouveau = button("Nouveau", () -> {
            table.clearSelection();
            for (JTextField f : new JTextField[]{nom, prenom, email, tel, ordre, mdp}) f.setText("");
            nom.requestFocusInWindow();
        });
        Runnable etat = () -> {
            boolean choisi = table.getSelectedRow() >= 0;
            boolean medecin = "MEDECIN".equals(role.getSelectedItem());
            creer.setEnabled(!choisi);
            role.setEnabled(!choisi);
            mdp.setEnabled(!choisi);
            ordre.setEnabled(!choisi && medecin);
            spec.setEnabled(!choisi && medecin);
            modifier.setEnabled(choisi);
            actif.setEnabled(choisi);
            valider.setEnabled(choisi && medecin);
            refuser.setEnabled(choisi && medecin);
        };
        role.addActionListener(e -> etat.run());
        table.getSelectionModel().addListSelectionListener(e -> {
            int i = table.getSelectedRow();
            if (i >= 0) {
                nom.setText(text(table.getValueAt(i, 1)));
                prenom.setText(text(table.getValueAt(i, 2)));
                email.setText(text(table.getValueAt(i, 3)));
                tel.setText(text(table.getValueAt(i, 4)));
                role.setSelectedItem(text(table.getValueAt(i, 5)));
            }
            etat.run();
        });
        JPanel form = form("Nom", nom, "Prénom", prenom, "Email", email, "Téléphone", tel, "Mot de passe", mdp,
                "Rôle", role, "N° d'ordre (médecin)", ordre, "Spécialité (médecin)", spec);
        JPanel liste = new JPanel(new BorderLayout(0, 8));
        liste.add(form("Rechercher", recherche), BorderLayout.NORTH);
        liste.add(new JScrollPane(table), BorderLayout.CENTER);
        charger.run();
        etat.run();
        window("Comptes utilisateurs", form, liste, buttons(creer, modifier, actif, valider, refuser, nouveau));
    }

    private void consultation(Long medecinId) {
        JComboBox<Choix> rdv = new JComboBox<>(consult.rendezVousOuverts(medecinId).toArray(new Choix[0]));
        JTextField motif = new JTextField(), diagnostic = new JTextField(), reco = new JTextField();
        JTextArea notes = new JTextArea(4, 40);
        DefaultTableModel m = new DefaultTableModel(new Object[]{"Médicament", "Dosage", "Posologie", "Durée (j)"}, 0);
        JTable table = new JTable(m);
        table.putClientProperty("terminateEditOnFocusLost", true);
        Runnable charger = () -> {
            if (rdv.getSelectedItem() == null) return;
            ConsultationService.Fiche f = consult.fiche(id(rdv));
            motif.setText(f.motif());
            diagnostic.setText(f.diagnostic());
            notes.setText(f.notes());
            reco.setText(f.recommandations());
            fill(m, f.lignes());
        };
        rdv.addActionListener(e -> run(charger::run));
        JPanel form = form("Rendez-vous", rdv, "Motif", motif, "Diagnostic", diagnostic,
                "Notes", new JScrollPane(notes), "Recommandations (ordonnance)", reco);
        JPanel buttons = buttons(
                button("Enregistrer la fiche", () -> {
                    consult.enregistrerFiche(id(rdv), motif.getText(), diagnostic.getText(), notes.getText());
                    info("Fiche enregistrée.");
                }),
                button("Ajouter médicament", () -> m.addRow(new Object[]{"", "", "", ""})),
                button("Retirer médicament", () -> {
                    if (table.isEditing()) table.getCellEditor().stopCellEditing();
                    if (table.getSelectedRow() >= 0) m.removeRow(table.getSelectedRow());
                }),
                button("Enregistrer l'ordonnance", () -> {
                    if (table.isEditing()) table.getCellEditor().stopCellEditing();
                    List<String[]> lignes = new ArrayList<>();
                    for (int i = 0; i < m.getRowCount(); i++) {
                        String[] l = new String[4];
                        for (int j = 0; j < 4; j++) l[j] = text(m.getValueAt(i, j));
                        lignes.add(l);
                    }
                    consult.enregistrerOrdonnance(id(rdv), reco.getText(), lignes);
                    info("Ordonnance enregistrée.");
                }),
                button("Ordonnance PDF", () -> {
                    Long rdvId = id(rdv);
                    File f = choose("ordonnance.pdf");
                    if (f == null) return;
                    consult.ordonnancePdf(rdvId, f);
                    info("PDF créé.");
                }));
        run(charger::run);
        window("Consultation et ordonnance", form, new JScrollPane(table), buttons);
    }

    private void historique() {
        JComboBox<Choix> patient = new JComboBox<>(consult.patients().toArray(new Choix[0]));
        DefaultTableModel m = model("Date", "Médecin", "Motif", "Diagnostic", "Notes", "Statut");
        Runnable charger = () -> {
            if (patient.getSelectedItem() != null) fill(m, consult.historique(id(patient)));
        };
        patient.addActionListener(e -> run(charger::run));
        run(charger::run);
        window("Historique patient", form("Patient", patient), new JScrollPane(new JTable(m)), new JPanel());
    }

    private void paiements() {
        JComboBox<Choix> c = new JComboBox<>(factures.consultations().toArray(new Choix[0]));
        JTextField total = new JTextField(String.valueOf(factures.tarif())), verse = new JTextField("0");
        JComboBox<ModePaiement> mode = new JComboBox<>(ModePaiement.values());
        DefaultTableModel m = model("Consultation", "Patient", "Total", "Payé", "Reste", "Statut");
        Runnable charger = () -> fill(m, factures.impayes());
        JPanel form = form("Consultation", c, "Tarif (MAD)", total, "Montant versé", verse, "Mode", mode);
        JPanel buttons = buttons(
                button("Enregistrer paiement", () -> {
                    factures.payer(id(c), number(total), number(verse), (ModePaiement) mode.getSelectedItem());
                    charger.run();
                    verse.setText("0");
                    info("Paiement enregistré.");
                }),
                button("Reçu PDF", () -> {
                    Long consultationId = id(c);
                    File f = choose("recu.pdf");
                    if (f == null) return;
                    factures.recuPdf(consultationId, f);
                    info("PDF créé.");
                }));
        charger.run();
        window("Paiements et impayés", form, new JScrollPane(new JTable(m)), buttons);
    }

    private void statistiques() {
        JTextField du = new JTextField(LocalDate.now().withDayOfMonth(1).toString()),
                au = new JTextField(LocalDate.now().toString());
        DefaultTableModel m = model("Date", "Montant (MAD)");
        JLabel total = new JLabel("Total : 0");
        List<Object[]> lignes = new ArrayList<>();
        Action calculer = () -> {
            lignes.clear();
            lignes.addAll(factures.chiffreAffaires(LocalDate.parse(du.getText().trim()),
                    LocalDate.parse(au.getText().trim())));
            fill(m, lignes);
            total.setText("Total : " + lignes.stream().mapToDouble(l -> (Double) l[1]).sum() + " MAD");
        };
        JPanel buttons = buttons(button("Calculer", calculer),
                button("Export Excel", () -> {
                    calculer.run();
                    File f = choose("chiffre_affaires.xlsx");
                    if (f != null) factures.exportExcel(lignes, f);
                }),
                button("Export PDF", () -> {
                    calculer.run();
                    File f = choose("chiffre_affaires.pdf");
                    if (f != null) factures.exportPdf(lignes, f);
                }));
        buttons.add(total);
        run(calculer);
        window("Chiffre d'affaires", form("Du (aaaa-mm-jj)", du, "Au (aaaa-mm-jj)", au),
                new JScrollPane(new JTable(m)), buttons);
    }

    // ---- helpers ----
    private interface Action {
        void run() throws Exception;
    }

    private void run(Action a) {
        try {
            a.run();
        } catch (NumberFormatException e) {
            error("Montant ou nombre invalide.");
        } catch (DateTimeParseException e) {
            error("Date invalide. Format attendu : aaaa-mm-jj.");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void item(JMenu menu, String label, Action a) {
        JMenuItem i = new JMenuItem(label);
        i.addActionListener(e -> run(() -> {
            for (JInternalFrame f : desktop.getAllFrames()) {
                if (label.equals(f.getTitle())) {
                    f.setIcon(false);
                    f.setSelected(true);
                    f.toFront();
                    return;
                }
            }
            a.run();
        }));
        menu.add(i);
    }

    private JButton button(String label, Action a) {
        JButton b = new JButton(label);
        b.addActionListener(e -> run(a));
        return b;
    }

    private static JPanel buttons(JButton... all) {
        JPanel p = new JPanel();
        for (JButton b : all) p.add(b);
        return p;
    }

    private static JPanel form(Object... pairs) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 8, 5, 8);
        for (int i = 0; i < pairs.length; i += 2) {
            int colonnes = pairs.length > 10 ? 2 : 1;
            g.gridy = i / 2 / colonnes;
            g.gridx = i / 2 % colonnes * 2;
            g.weightx = 0;
            p.add(new JLabel((String) pairs[i]), g);
            g.gridx++;
            g.weightx = 1;
            p.add((JComponent) pairs[i + 1], g);
        }
        return p;
    }

    private void window(String title, JComponent top, JComponent center, JComponent bottom) {
        JInternalFrame f = new JInternalFrame(title, true, true, true, true);
        f.add(top, BorderLayout.NORTH);
        f.add(center, BorderLayout.CENTER);
        f.add(bottom, BorderLayout.SOUTH);
        style(f.getContentPane());
        f.setSize(Math.min(960, desktop.getWidth()), Math.min(660, desktop.getHeight()));
        desktop.add(f);
        f.setLayout(new BorderLayout(0, 12));
        ((JComponent) f.getContentPane()).setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        f.setVisible(true);
        f.toFront();
    }

    // ---- modern look, only for these windows ----
    private static final Color BLUE = new Color(37, 99, 235), RED = new Color(220, 38, 38),
            BACKGROUND = new Color(248, 250, 252), TEXT = new Color(30, 41, 59),
            BORDER = new Color(203, 213, 225), SELECTION = new Color(219, 234, 254);
    private static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13), BOLD = FONT.deriveFont(Font.BOLD);

    private static void style(java.awt.Component c) {
        if (c instanceof JScrollBar) return;
        c.setFont(FONT);
        c.setForeground(TEXT);
        if (c instanceof JComboBox<?>) {
            c.setBackground(Color.WHITE);
            return;
        }
        if (c instanceof JButton b) {
            boolean danger = b.getText().startsWith("Refuser") || b.getText().startsWith("Retirer");
            boolean main = b.getParent() != null && b.getParent().getComponent(0) == b;
            Color base = danger ? RED : main ? BLUE : Color.WHITE;
            Color fore = danger || main ? Color.WHITE : TEXT;
            b.setUI(new BasicButtonUI());
            b.setFont(BOLD);
            b.setOpaque(true);
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(danger || main ? base : BORDER),
                    BorderFactory.createEmptyBorder(9, 16, 9, 16)));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Runnable couleur = () -> {
                boolean on = b.isEnabled();
                b.setBackground(!on ? BACKGROUND : b.getModel().isRollover()
                        ? (base == Color.WHITE ? SELECTION : base.darker()) : base);
                b.setForeground(on ? fore : Color.GRAY);
            };
            b.getModel().addChangeListener(e -> couleur.run());
            couleur.run();
            return;
        }
        if (c instanceof JTextField t) {
            t.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        } else if (c instanceof JTextArea a) {
            a.setMargin(new Insets(6, 8, 6, 8));
        } else if (c instanceof JTable t) {
            t.setRowHeight(30);
            t.setShowVerticalLines(false);
            t.setGridColor(BORDER);
            t.setSelectionBackground(SELECTION);
            t.setSelectionForeground(TEXT);
            t.getTableHeader().setFont(BOLD);
            t.getTableHeader().setBackground(SELECTION);
            t.getTableHeader().setForeground(TEXT);
        } else if (c instanceof JScrollPane p) {
            p.setBorder(BorderFactory.createLineBorder(BORDER));
            p.getViewport().setBackground(Color.WHITE);
        } else if (c instanceof JPanel) {
            c.setBackground(BACKGROUND);
        }
        if (c instanceof Container box) {
            for (java.awt.Component child : box.getComponents()) style(child);
        }
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private static void fill(DefaultTableModel m, List<Object[]> rows) {
        m.setRowCount(0);
        rows.forEach(m::addRow);
    }

    private static Long selected(JTable t) {
        if (t.getSelectedRow() < 0) throw new IllegalStateException("Sélectionnez une ligne.");
        return (Long) t.getValueAt(t.getSelectedRow(), 0);
    }

    private static Long id(JComboBox<Choix> box) {
        Choix c = (Choix) box.getSelectedItem();
        if (c == null) throw new IllegalStateException("Aucun élément sélectionné.");
        return c.id();
    }

    private static String text(Object o) {
        return o == null ? "" : o.toString().trim();
    }

    private static double number(JTextField f) {
        return Double.parseDouble(f.getText().trim().replace(',', '.'));
    }

    private File choose(String name) {
        JFileChooser c = new JFileChooser();
        c.setSelectedFile(new File(name));
        return c.showSaveDialog(desktop) == JFileChooser.APPROVE_OPTION ? c.getSelectedFile() : null;
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(desktop, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(desktop, question, "Confirmation",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(desktop, message);
    }
}
