package com.emsi.telemedecine.medigest;

import com.emsi.telemedecine.entity.*;
import com.emsi.telemedecine.enums.StatutConsultation;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.*;
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class ConsultationService {
    public record Fiche(String motif, String diagnostic, String notes, String recommandations,
                        List<Object[]> lignes) {
    }

    private final RendezVousRepository rendezVous;
    private final ConsultationRepository consultations;
    private final PatientRepository patients;
    private final DossierMedicalRepository dossiers;
    private final DiagnosticRepository diagnostics;

    public ConsultationService(RendezVousRepository rendezVous, ConsultationRepository consultations,
                               PatientRepository patients, DossierMedicalRepository dossiers,
                               DiagnosticRepository diagnostics) {
        this.rendezVous = rendezVous;
        this.consultations = consultations;
        this.patients = patients;
        this.dossiers = dossiers;
        this.diagnostics = diagnostics;
    }

    public List<Choix> rendezVousOuverts(Long medecinId) {
        return rendezVous.findAll().stream()
                .filter(r -> r.getMedecin().getId().equals(medecinId))
                .filter(r -> r.getStatut() != StatutRendezVous.ANNULE && r.getStatut() != StatutRendezVous.REFUSE)
                .map(r -> new Choix(r.getId(), DateHelper.format(r.getDate()) + " " + DateHelper.format(r.getHeure())
                        + " - " + nom(r.getPatient()) + " / Dr " + nom(r.getMedecin())))
                .toList();
    }

    public List<Choix> patients() {
        return patients.findAll().stream().map(p -> new Choix(p.getId(), nom(p))).toList();
    }

    public Fiche fiche(Long rdvId) {
        RendezVous r = rendezVous.findById(rdvId).orElseThrow();
        Consultation c = consultations.findByRendezVousId(rdvId).orElse(null);
        CompteRendu cr = c == null ? null : c.getCompteRendu();
        Ordonnance o = c == null ? null : c.getOrdonnance();
        List<Object[]> lignes = o == null ? List.of() : o.getLignes().stream()
                .map(l -> new Object[]{l.getNomMedicament(), l.getDosage(), l.getPosologie(), l.getDureeJours()})
                .toList();
        return new Fiche(r.getMotif(), cr == null ? "" : cr.getDiagnostic(), cr == null ? "" : cr.getObservations(),
                o == null ? "" : o.getRecommandations(), lignes);
    }

    public void enregistrerFiche(Long rdvId, String motif, String diagnostic, String notes) {
        if (diagnostic.isBlank()) throw new IllegalArgumentException("Diagnostic obligatoire.");
        Consultation c = consultation(rdvId);
        RendezVous r = c.getRendezVous();
        r.setMotif(motif);
        r.setStatut(StatutRendezVous.TERMINE);
        c.setStatut(StatutConsultation.TERMINEE);
        c.setDateFin(LocalDateTime.now());
        CompteRendu cr = c.getCompteRendu();
        if (cr == null) {
            cr = new CompteRendu();
            cr.setConsultation(c);
            c.setCompteRendu(cr);
        }
        if (!diagnostic.equals(cr.getDiagnostic())) {
            DossierMedical d = dossiers.findByPatientId(r.getPatient().getId())
                    .orElseGet(() -> dossiers.save(new DossierMedical(null, null, LocalDate.now(), r.getPatient())));
            diagnostics.save(new Diagnostic(diagnostic, LocalDate.now(), d));
        }
        cr.setDiagnostic(diagnostic);
        cr.setObservations(notes);
    }

    public List<Object[]> historique(Long patientId) {
        return consultations.findByRendezVousPatientId(patientId).stream()
                .sorted(Comparator.comparing((Consultation c) -> c.getRendezVous().getDate()).reversed())
                .map(c -> {
                    CompteRendu cr = c.getCompteRendu();
                    return new Object[]{DateHelper.format(c.getRendezVous().getDate()),
                            "Dr " + nom(c.getRendezVous().getMedecin()), c.getRendezVous().getMotif(),
                            cr == null ? "" : cr.getDiagnostic(), cr == null ? "" : cr.getObservations(),
                            c.getStatut()};
                }).toList();
    }

    public void enregistrerOrdonnance(Long rdvId, String recommandations, List<String[]> lignes) {
        List<LigneOrdonnance> nouvelles = new ArrayList<>();
        for (String[] l : lignes) {
            if (l[0].isBlank()) continue;
            Integer duree = l[3].isBlank() ? null : Integer.valueOf(l[3].trim());
            if (duree != null && duree <= 0) throw new IllegalArgumentException("Durée invalide.");
            nouvelles.add(new LigneOrdonnance(null, null, l[0], l[1], l[2], duree));
        }
        if (nouvelles.isEmpty()) throw new IllegalArgumentException("Ajoutez au moins un médicament.");
        Consultation c = consultation(rdvId);
        Ordonnance o = c.getOrdonnance();
        if (o == null) {
            o = new Ordonnance();
            o.setConsultation(c);
            c.setOrdonnance(o);
        }
        o.setRecommandations(recommandations);
        o.getLignes().clear();
        for (LigneOrdonnance l : nouvelles) {
            l.setOrdonnance(o);
            o.getLignes().add(l);
        }
    }

    public void ordonnancePdf(Long rdvId, File fichier) throws Exception {
        Consultation c = consultations.findByRendezVousId(rdvId).orElse(null);
        if (c == null || c.getOrdonnance() == null)
            throw new IllegalStateException("Enregistrez l'ordonnance d'abord.");
        Ordonnance o = c.getOrdonnance();
        try (FileOutputStream out = new FileOutputStream(fichier)) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("MediGest - Ordonnance"));
            doc.add(new Paragraph("Date : " + DateHelper.format(o.getDateCreation())));
            doc.add(new Paragraph("Médecin : Dr " + nom(c.getRendezVous().getMedecin())));
            doc.add(new Paragraph("Patient : " + nom(c.getRendezVous().getPatient())));
            doc.add(new Paragraph(" "));
            PdfPTable t = new PdfPTable(4);
            t.setWidthPercentage(100);
            for (String h : new String[]{"Médicament", "Dosage", "Posologie", "Durée (j)"}) t.addCell(h);
            for (LigneOrdonnance l : o.getLignes()) {
                t.addCell(l.getNomMedicament());
                t.addCell(texte(l.getDosage()));
                t.addCell(texte(l.getPosologie()));
                t.addCell(texte(l.getDureeJours()));
            }
            doc.add(t);
            doc.add(new Paragraph("Recommandations : " + texte(o.getRecommandations())));
            doc.close();
        }
    }

    private Consultation consultation(Long rdvId) {
        return consultations.findByRendezVousId(rdvId).orElseGet(() -> {
            Consultation c = new Consultation();
            c.setRendezVous(rendezVous.findById(rdvId).orElseThrow());
            c.setDateDebut(LocalDateTime.now());
            c.setStatut(StatutConsultation.EN_COURS);
            return consultations.save(c);
        });
    }

    private static String texte(Object o) {
        return o == null ? "" : o.toString();
    }

    private static String nom(User u) {
        return StringHelper.fullName(u.getPrenom(), u.getNom());
    }
}
