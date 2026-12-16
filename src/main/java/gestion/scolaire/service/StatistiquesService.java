package gestion.scolaire.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gestion.scolaire.dto.StatistiquesDTO;
import gestion.scolaire.dto.StatistiquesDTO.*;
import gestion.scolaire.model.*;
import gestion.scolaire.repository.*;
import lombok.RequiredArgsConstructor;

/**
 * Calcule les statistiques du tableau de bord pour l'année scolaire sélectionnée
 * (en-tête X-Annee-Id, sinon année active).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiquesService {

    private static final String INSCRIT = "INSCRIT";
    private static final String ABANDONNE = "ABANDONNE";
    private static final String NON_RENSEIGNE = "NON_RENSEIGNE";

    private final AnneeScolaireService anneeScolaireService;
    private final AnneeScolaireRepository anneeRepository;
    private final InscriptionRepository inscriptionRepository;
    private final EnseignantRepository enseignantRepository;
    private final AffectationRepository affectationRepository;
    private final BulletinRepository bulletinRepository;
    private final AppelRepository appelRepository;
    private final SeanceRepository seanceRepository;
    private final PaiementRepository paiementRepository;
    private final DepenseRepository depenseRepository;
    private final ParametreEcoleService parametreEcoleService;

    /**
     * @param date        date de référence pour l'absentéisme (jour / mois) et les cours du jour ; par défaut aujourd'hui
     * @param periode     numéro de période pour la réussite (facultatif ; sans valeur = moyenne annuelle)
     * @param typePeriode type de période pour la réussite (facultatif)
     */
    public StatistiquesDTO getStatistiques(LocalDate date, Integer periode, TypePeriode typePeriode) {
        AnneeScolaire annee = anneeScolaireService.getAnneeCourante();
        LocalDate ref = date != null ? date : LocalDate.now();
        List<Inscription> inscriptions = inscriptionRepository.findByAnneeScolaireId(annee.getId());

        return new StatistiquesDTO(
                annee.getLibelle(),
                globales(annee, inscriptions),
                reussite(annee, periode, typePeriode),
                absenteisme(annee, ref),
                cours(annee, ref),
                finances(annee, inscriptions));
    }

    // ───────────────────────────── Statistiques globales ─────────────────────────────

    private Globales globales(AnneeScolaire annee, List<Inscription> inscriptions) {
        List<Inscription> inscrits = inscriptions.stream().filter(i -> INSCRIT.equals(i.getStatut())).toList();

        List<CompteParLibelle> parAn = anneeRepository.findAll().stream()
                .sorted(Comparator.comparing(AnneeScolaire::getDateDebut, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(AnneeScolaire::getId))
                .map(a -> new CompteParLibelle(a.getLibelle(),
                        inscriptionRepository.findByAnneeScolaireId(a.getId()).stream()
                                .filter(i -> INSCRIT.equals(i.getStatut()))
                                .map(i -> i.getEtudiant().getId()).distinct().count()))
                .toList();

        List<CompteParLibelle> parClasse = inscrits.stream()
                .collect(Collectors.groupingBy(i -> i.getClasse().getNom(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new CompteParLibelle(e.getKey(), e.getValue()))
                .toList();

        List<Etudiant> eleves = inscrits.stream().map(Inscription::getEtudiant).distinct().toList();
        List<Enseignant> enseignants = enseignantRepository.findAll().stream().filter(Utilisateur::isActif).toList();
        long affectes = affectationRepository.findByAnneeScolaireId(annee.getId()).stream()
                .map(a -> a.getEnseignant().getId()).distinct().count();

        return new Globales(
                eleves.size(),
                parAn,
                parClasse,
                compterParGenre(eleves),
                enseignants.size(),
                affectes,
                compterParGenre(enseignants));
    }

    private Map<String, Long> compterParGenre(List<? extends Utilisateur> personnes) {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put(Genre.MASCULIN.name(), 0L);
        m.put(Genre.FEMININ.name(), 0L);
        m.put(NON_RENSEIGNE, 0L);
        for (Utilisateur u : personnes) {
            String cle = u.getGenre() != null ? u.getGenre().name() : NON_RENSEIGNE;
            m.merge(cle, 1L, Long::sum);
        }
        return m;
    }

    // ───────────────────────────── Réussite ─────────────────────────────

    /** Moyenne d'un élève dans une classe (annuelle = moyenne de ses bulletins de l'année). */
    private record MoyenneEleve(String nom, String classe, double moyenne) {
    }

    private Reussite reussite(AnneeScolaire annee, Integer periode, TypePeriode typePeriode) {
        double noteMax = parametreEcoleService.getParametres().getNoteMaximum();
        if (noteMax <= 0) noteMax = 20;
        double seuil = noteMax / 2;

        boolean parPeriode = periode != null && typePeriode != null;
        List<Bulletin> bulletins = parPeriode
                ? bulletinRepository.findByAnneeScolaireIdAndPeriodeAndTypePeriode(annee.getId(), periode, typePeriode)
                : bulletinRepository.findByAnneeScolaireId(annee.getId());

        // Une moyenne par élève et par classe (moyenne de ses bulletins retenus)
        List<MoyenneEleve> moyennes = bulletins.stream()
                .filter(b -> b.getEtudiant() != null && b.getClasse() != null)
                .collect(Collectors.groupingBy(b -> b.getEtudiant().getId() + "-" + b.getClasse().getId()))
                .values().stream()
                .map(liste -> {
                    Bulletin b = liste.get(0);
                    double moy = liste.stream().mapToDouble(Bulletin::getMoyenneGenerale).average().orElse(0);
                    return new MoyenneEleve(b.getEtudiant().getPrenom() + " " + b.getEtudiant().getNom(),
                            b.getClasse().getNom(), arrondi(moy));
                })
                .toList();

        List<ReussiteClasse> parClasse = moyennes.stream()
                .collect(Collectors.groupingBy(MoyenneEleve::classe))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> {
                    List<MoyenneEleve> l = e.getValue();
                    MoyenneEleve premier = l.stream().max(Comparator.comparingDouble(MoyenneEleve::moyenne)).orElse(null);
                    MoyenneEleve dernier = l.stream().min(Comparator.comparingDouble(MoyenneEleve::moyenne)).orElse(null);
                    long reussis = l.stream().filter(m -> m.moyenne() >= seuil).count();
                    return new ReussiteClasse(e.getKey(), l.size(), reussis, pourcentage(reussis, l.size()),
                            arrondi(l.stream().mapToDouble(MoyenneEleve::moyenne).average().orElse(0)),
                            premier != null ? premier.moyenne() : null, premier != null ? premier.nom() : null,
                            dernier != null ? dernier.moyenne() : null, dernier != null ? dernier.nom() : null);
                })
                .toList();

        MoyenneEleve premier = moyennes.stream().max(Comparator.comparingDouble(MoyenneEleve::moyenne)).orElse(null);
        MoyenneEleve dernier = moyennes.stream().min(Comparator.comparingDouble(MoyenneEleve::moyenne)).orElse(null);
        long reussis = moyennes.stream().filter(m -> m.moyenne() >= seuil).count();

        return new Reussite(
                parPeriode ? typePeriode.name() + " " + periode : "Annuelle",
                seuil, noteMax,
                moyennes.size(), reussis, pourcentage(reussis, moyennes.size()),
                premier != null ? premier.moyenne() : null,
                premier != null ? premier.nom() + " (" + premier.classe() + ")" : null,
                dernier != null ? dernier.moyenne() : null,
                dernier != null ? dernier.nom() + " (" + dernier.classe() + ")" : null,
                parClasse);
    }

    // ───────────────────────────── Absentéisme ─────────────────────────────

    private Absenteisme absenteisme(AnneeScolaire annee, LocalDate ref) {
        List<Appel> appels = appelRepository.findBySeanceAnneeScolaireId(annee.getId()).stream()
                .filter(a -> a.getSeance() != null && a.getSeance().getDate() != null)
                .toList();

        YearMonth mois = YearMonth.from(ref);
        Predicate<Appel> duJour = a -> a.getSeance().getDate().equals(ref);
        Predicate<Appel> duMois = a -> YearMonth.from(a.getSeance().getDate()).equals(mois);

        List<AbsenteismeClasse> parClasse = appels.stream()
                .filter(a -> a.getSeance().getAffectation() != null && a.getSeance().getAffectation().getClasse() != null)
                .collect(Collectors.groupingBy(a -> a.getSeance().getAffectation().getClasse().getNom()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new AbsenteismeClasse(e.getKey(),
                        taux(e.getValue(), duJour), taux(e.getValue(), duMois), taux(e.getValue(), a -> true)))
                .toList();

        return new Absenteisme(ref, taux(appels, duJour), taux(appels, duMois), taux(appels, a -> true), parClasse);
    }

    private TauxAbsence taux(List<Appel> appels, Predicate<Appel> filtre) {
        List<Appel> l = appels.stream().filter(filtre).toList();
        long absences = l.stream().filter(a -> a.getStatut() == StatutPresence.ABSENT).count();
        long retards = l.stream().filter(a -> a.getStatut() == StatutPresence.RETARD).count();
        return new TauxAbsence(l.size(), absences, retards, pourcentage(absences, l.size()));
    }

    // ───────────────────────────── Cours (séances) ─────────────────────────────

    private Cours cours(AnneeScolaire annee, LocalDate date) {
        List<Seance> seances = seanceRepository.findByAnneeScolaireId(annee.getId());
        List<Seance> duJour = seances.stream().filter(s -> date.equals(s.getDate())).toList();

        List<BilanCoursEnseignant> parEnseignant = seances.stream()
                .filter(s -> s.getAffectation() != null && s.getAffectation().getEnseignant() != null)
                .collect(Collectors.groupingBy(s -> {
                    Enseignant e = s.getAffectation().getEnseignant();
                    return e.getPrenom() + " " + e.getNom();
                }))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new BilanCoursEnseignant(e.getKey(),
                        bilan(e.getValue().stream().filter(s -> date.equals(s.getDate())).toList()),
                        bilan(e.getValue())))
                .toList();

        return new Cours(date, bilan(duJour), parEnseignant);
    }

    private BilanCours bilan(List<Seance> seances) {
        List<Seance> assures = seances.stream()
                .filter(s -> s.getStatut() == StatutSeance.TERMINEE || s.getStatut() == StatutSeance.EN_COURS).toList();
        List<Seance> manques = seances.stream().filter(s -> s.getStatut() == StatutSeance.NON_EFFECTUEE).toList();
        long planifies = seances.stream().filter(s -> s.getStatut() == StatutSeance.PLANIFIEE).count();
        return new BilanCours(assures.size(), heures(assures), manques.size(), heures(manques), planifies);
    }

    private double heures(List<Seance> seances) {
        long minutes = seances.stream()
                .filter(s -> s.getHeureDebut() != null && s.getHeureFin() != null && s.getHeureFin().isAfter(s.getHeureDebut()))
                .mapToLong(s -> Duration.between(s.getHeureDebut(), s.getHeureFin()).toMinutes())
                .sum();
        return arrondi(minutes / 60.0);
    }

    // ───────────────────────────── Finances ─────────────────────────────

    private Finances finances(AnneeScolaire annee, List<Inscription> inscriptions) {
        double percu = paiementRepository.findByAnneeId(annee.getId()).stream()
                .mapToDouble(Paiement::getMontant).sum();

        double du = 0;
        double recouvre = 0;
        for (Inscription i : inscriptions) {
            if (ABANDONNE.equals(i.getStatut())) continue;
            du += Math.max(0, fraisNets(i));
            recouvre += i.getPaiements() == null ? 0
                    : i.getPaiements().stream().filter(Objects::nonNull).mapToDouble(Paiement::getMontant).sum();
        }

        Double depensesSomme = depenseRepository.sumMontantByAnnee(annee.getId());
        double depenses = depensesSomme != null ? depensesSomme : 0;

        Double taux = du > 0 ? arrondi(Math.min(recouvre, du) / du * 100) : null;
        return new Finances(arrondi(percu), arrondi(du), arrondi(recouvre), taux,
                arrondi(depenses), arrondi(percu - depenses));
    }

    /** Frais nets d'une inscription (même règle que PaiementService : copie des frais, sinon frais de la filière). */
    private double fraisNets(Inscription i) {
        Filiere f = i.getClasse() != null ? i.getClasse().getFiliere() : null;
        double fi = i.getFraisInscription() > 0 ? i.getFraisInscription() : (f != null ? f.getFraisInscription() : 0);
        double fs = i.getFraisScolarite() > 0 ? i.getFraisScolarite() : (f != null ? f.getFraisScolarite() : 0);
        return fi + fs - i.getMontantReduction();
    }

    // ───────────────────────────── Utilitaires ─────────────────────────────

    private static Double pourcentage(long part, long total) {
        return total > 0 ? arrondi(part * 100.0 / total) : null;
    }

    private static double arrondi(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
