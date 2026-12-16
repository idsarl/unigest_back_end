package gestion.scolaire.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Statistiques du tableau de bord pour une année scolaire (l'année sélectionnée).
 */
public record StatistiquesDTO(
        String annee,
        Globales globales,
        Reussite reussite,
        Absenteisme absenteisme,
        Cours cours,
        Finances finances) {

    // ───────────────────────────── Statistiques globales ─────────────────────────────

    public record Globales(
            long elevesAnnee,                       // élèves inscrits (statut INSCRIT) dans l'année
            List<CompteParLibelle> elevesParAn,     // élèves inscrits, pour chaque année scolaire
            List<CompteParLibelle> elevesParClasse, // élèves inscrits par classe dans l'année
            Map<String, Long> elevesParGenre,       // MASCULIN / FEMININ / NON_RENSEIGNE
            long enseignants,                       // enseignants actifs
            long enseignantsAffectes,               // enseignants ayant une affectation dans l'année
            Map<String, Long> enseignantsParGenre) {
    }

    public record CompteParLibelle(String libelle, long nombre) {
    }

    // ───────────────────────────── Réussite ─────────────────────────────

    public record Reussite(
            String periode,               // "Annuelle" ou ex. "TRIMESTRE 1"
            double seuil,                 // moyenne minimale pour réussir (moitié de la note maximale)
            double noteMaximum,
            long elevesEvalues,
            long elevesReussis,
            Double tauxReussite,          // en %, null si aucun bulletin
            Double moyennePremier,
            String nomPremier,
            Double moyenneDernier,
            String nomDernier,
            List<ReussiteClasse> parClasse) {
    }

    public record ReussiteClasse(
            String classe,
            long elevesEvalues,
            long elevesReussis,
            Double tauxReussite,
            Double moyenneClasse,
            Double moyennePremier,
            String nomPremier,
            Double moyenneDernier,
            String nomDernier) {
    }

    // ───────────────────────────── Absentéisme ─────────────────────────────

    public record Absenteisme(
            LocalDate dateReference,
            TauxAbsence globalJour,
            TauxAbsence globalMois,
            TauxAbsence globalAnnee,
            List<AbsenteismeClasse> parClasse) {
    }

    public record AbsenteismeClasse(String classe, TauxAbsence jour, TauxAbsence mois, TauxAbsence annee) {
    }

    /** absences / appels ; taux en %, null si aucun appel sur la période. */
    public record TauxAbsence(long appels, long absences, long retards, Double taux) {
    }

    // ───────────────────────────── Cours (séances) ─────────────────────────────

    public record Cours(
            LocalDate date,
            BilanCours global,
            List<BilanCoursEnseignant> parEnseignant) {
    }

    public record BilanCours(
            long assures, double heuresAssurees,
            long manques, double heuresManquees,
            long planifies) {
    }

    public record BilanCoursEnseignant(String enseignant, BilanCours jour, BilanCours annee) {
    }

    // ───────────────────────────── Finances ─────────────────────────────

    public record Finances(
            double montantPercu,          // somme des paiements de l'année
            double montantDu,             // frais nets (frais - réduction) des inscriptions non abandonnées
            double montantRecouvre,       // paiements reçus sur ces inscriptions
            Double tauxRecouvrement,      // montantRecouvre / montantDu, en %
            double totalDepenses,
            double benefice) {            // montantPercu - totalDepenses
    }
}
