package com.emsi.telemedecine.medigest;

import com.emsi.telemedecine.entity.*;
import com.emsi.telemedecine.enums.*;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.helper.StringHelper;
import com.emsi.telemedecine.repository.*;
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional
public class FacturationService {
    private final ConsultationRepository consultations;
    private final PaiementRepository paiements;
    private final double tarif;

    public FacturationService(ConsultationRepository consultations, PaiementRepository paiements,
                              @Value("${medigest.tarif-consultation:200}") double tarif) {
        this.consultations = consultations;
        this.paiements = paiements;
        this.tarif = tarif;
    }

    public double tarif() {
        return tarif;
    }

    public List<Choix> consultations() {
        return consultations.findAll().stream().map(c -> new Choix(c.getId(),
                DateHelper.format(c.getRendezVous().getDate()) + " - " + patient(c))).toList();
    }

    /** Adds a payment; the total (montant) is fixed by the first one. */
    public void payer(Long consultationId, double total, double verse, ModePaiement mode) {
        Consultation c = consultations.findById(consultationId).orElseThrow();
        Paiement p = paiements.findByConsultationId(consultationId).orElse(null);
        if (p == null) {
            if (total <= 0) throw new IllegalArgumentException("Tarif invalide.");
            p = new Paiement();
            p.setConsultation(c);
            p.setMontant(total);
        }
        double paye = p.getMontantPaye() + verse;
        if (verse < 0 || paye > p.getMontant()) throw new IllegalArgumentException("Montant versé invalide.");
        p.setMontantPaye(paye);
        if (verse > 0) {
            p.setModePaiement(mode);
            p.setDatePaiement(LocalDateTime.now());
        }
        p.setStatutPaiement(paye >= p.getMontant() ? StatutPaiement.PAYE
                : paye > 0 ? StatutPaiement.PARTIEL : StatutPaiement.IMPAYE);
        paiements.save(p);
    }

    public List<Object[]> impayes() {
        return paiements.findAll().stream()
                .filter(p -> p.getStatutPaiement() != StatutPaiement.PAYE)
                .map(p -> new Object[]{p.getConsultation().getId(), patient(p.getConsultation()), p.getMontant(),
                        p.getMontantPaye(), p.getMontant() - p.getMontantPaye(), p.getStatutPaiement()})
                .toList();
    }

    public void recuPdf(Long consultationId, File fichier) throws Exception {
        Paiement p = paiements.findByConsultationId(consultationId)
                .orElseThrow(() -> new IllegalStateException("Aucun paiement pour cette consultation."));
        try (FileOutputStream out = new FileOutputStream(fichier)) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("MediGest - Reçu"));
            doc.add(new Paragraph("Patient : " + patient(p.getConsultation())));
            doc.add(new Paragraph(p.genererRecu()));
            doc.add(new Paragraph("Versé : " + p.getMontantPaye() + " MAD"));
            doc.add(new Paragraph("Reste : " + (p.getMontant() - p.getMontantPaye()) + " MAD"));
            doc.add(new Paragraph("Date : " + DateHelper.format(p.getDatePaiement())));
            doc.close();
        }
    }

    /** Revenue per day, based on the date of the latest payment of each bill. */
    public List<Object[]> chiffreAffaires(LocalDate du, LocalDate au) {
        Map<LocalDate, Double> jours = new TreeMap<>();
        for (Paiement p : paiements.findAll()) {
            if (p.getDatePaiement() == null || p.getMontantPaye() <= 0) continue;
            LocalDate j = p.getDatePaiement().toLocalDate();
            if (!j.isBefore(du) && !j.isAfter(au)) jours.merge(j, p.getMontantPaye(), Double::sum);
        }
        return jours.entrySet().stream()
                .map(e -> new Object[]{DateHelper.format(e.getKey()), e.getValue()}).toList();
    }

    public void exportExcel(List<Object[]> lignes, File fichier) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(fichier)) {
            var sheet = wb.createSheet("Chiffre d'affaires");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("Date");
            h.createCell(1).setCellValue("Montant (MAD)");
            int i = 1;
            for (Object[] l : lignes) {
                Row r = sheet.createRow(i++);
                r.createCell(0).setCellValue((String) l[0]);
                r.createCell(1).setCellValue((Double) l[1]);
            }
            Row t = sheet.createRow(i);
            t.createCell(0).setCellValue("Total");
            if (i > 1) t.createCell(1).setCellFormula("SUM(B2:B" + i + ")");
            else t.createCell(1).setCellValue(0);
            wb.write(out);
        }
    }

    public void exportPdf(List<Object[]> lignes, File fichier) throws Exception {
        try (FileOutputStream out = new FileOutputStream(fichier)) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("MediGest - Chiffre d'affaires"));
            doc.add(new Paragraph(" "));
            PdfPTable t = new PdfPTable(2);
            t.addCell("Date");
            t.addCell("Montant (MAD)");
            double total = 0;
            for (Object[] l : lignes) {
                t.addCell((String) l[0]);
                t.addCell(String.valueOf(l[1]));
                total += (Double) l[1];
            }
            doc.add(t);
            doc.add(new Paragraph("Total : " + total + " MAD"));
            doc.close();
        }
    }

    private static String patient(Consultation c) {
        User u = c.getRendezVous().getPatient();
        return StringHelper.fullName(u.getPrenom(), u.getNom());
    }
}
