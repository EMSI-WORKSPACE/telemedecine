package com.emsi.telemedecine.service;

import com.emsi.telemedecine.entity.RendezVous;
import com.emsi.telemedecine.enums.StatutRendezVous;
import com.emsi.telemedecine.helper.DateHelper;
import com.emsi.telemedecine.repository.RendezVousRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Statistiques de patients d'un médecin, par jour ou par mois. */
@Service
public class StatistiqueService {

    // Règle : on compte les rendez-vous confirmés, en cours ou terminés, jusqu'à aujourd'hui inclus.
    // Un patient venu plusieurs fois compte une seule fois. Limite : un patient confirmé mais absent est compté.
    private static final Set<StatutRendezVous> STATUTS_COMPTES =
            EnumSet.of(StatutRendezVous.CONFIRME, StatutRendezVous.EN_COURS, StatutRendezVous.TERMINE);

    private final RendezVousRepository rendezVousRepository;

    public StatistiqueService(RendezVousRepository rendezVousRepository) {
        this.rendezVousRepository = rendezVousRepository;
    }

    /** Total du mois, puis une ligne par jour. */
    @Transactional(readOnly = true)
    public List<LigneStatistique> parJour(Long medecinId, YearMonth mois) {
        List<RendezVous> comptes = chargerComptes(medecinId, mois.atDay(1), mois.atEndOfMonth());
        List<LigneStatistique> lignes = new ArrayList<>();
        lignes.add(creerLigne("Total du mois", comptes));
        for (int jour = 1; jour <= mois.lengthOfMonth(); jour++) {
            LocalDate date = mois.atDay(jour);
            lignes.add(creerLigne(DateHelper.format(date),
                    comptes.stream().filter(r -> r.getDate().equals(date)).toList()));
        }
        return lignes;
    }

    /** Total de l'année, puis une ligne par mois. */
    @Transactional(readOnly = true)
    public List<LigneStatistique> parMois(Long medecinId, int annee) {
        List<RendezVous> comptes = chargerComptes(medecinId,
                LocalDate.of(annee, 1, 1), LocalDate.of(annee, 12, 31));
        List<LigneStatistique> lignes = new ArrayList<>();
        lignes.add(creerLigne("Total de l'année", comptes));
        for (Month mois : Month.values()) {
            lignes.add(creerLigne(mois.getDisplayName(TextStyle.FULL, Locale.FRENCH),
                    comptes.stream().filter(r -> r.getDate().getMonth() == mois).toList()));
        }
        return lignes;
    }

    private List<RendezVous> chargerComptes(Long medecinId, LocalDate debut, LocalDate fin) {
        return rendezVousRepository.findByMedecinId(medecinId).stream()
                .filter(r -> STATUTS_COMPTES.contains(r.getStatut()))
                .filter(r -> !r.getDate().isAfter(LocalDate.now()))
                .filter(r -> !r.getDate().isBefore(debut) && !r.getDate().isAfter(fin))
                .toList();
    }

    private LigneStatistique creerLigne(String periode, List<RendezVous> rendezVous) {
        long patients = rendezVous.stream().map(r -> r.getPatient().getId()).distinct().count();
        return new LigneStatistique(periode, patients, rendezVous.size());
    }
}
