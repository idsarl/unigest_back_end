package gestion.scolaire.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.Classe;
import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Inscription;
import gestion.scolaire.repository.AnneeScolaireRepository;
import gestion.scolaire.repository.ClasseRepository;
import gestion.scolaire.repository.EtudiantRepository;
import gestion.scolaire.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final EtudiantRepository etudiantRepository;
    private final ClasseRepository classeRepository;
    private final AnneeScolaireRepository anneeRepository;
    private final AnneeScolaireService anneeScolaireService;

    // ─────────────────────────────────────────────────────────────────────────
    // Écriture
    // ─────────────────────────────────────────────────────────────────────────

    public Inscription inscrireEtudiant(
            Long etudiantId,
            double montantReduction,
            String motifReduction,
            Long classeId,
            Long anneeId) {

        Etudiant etudiant = etudiantRepository.findById(etudiantId).orElseThrow();
        Classe classe     = classeRepository.findById(classeId).orElseThrow();
        AnneeScolaire annee = anneeRepository.findById(anneeId).orElseThrow();

        if (inscriptionRepository.existsByEtudiantIdAndAnneeScolaireIdAndStatut(
                etudiantId, annee.getId(), "INSCRIT")) {
            throw new RuntimeException("Cet étudiant est déjà inscrit pour cette année scolaire");
        }

        if (inscriptionRepository.existsByEtudiantIdAndClasseIdAndAnneeScolaireId(etudiantId, classeId, annee.getId())) {
            throw new RuntimeException("Cet étudiant est déjà inscrit dans cette classe pour cette année scolaire");
        }

        Inscription inscription = new Inscription();
        inscription.setEtudiant(etudiant);
        inscription.setClasse(classe);
        inscription.setAnneeScolaire(annee);
        inscription.setMontantReduction(montantReduction);
        inscription.setMotifReduction(motifReduction);
        inscription.setDateInscription(LocalDate.now());
        inscription.setStatut("INSCRIT");
        // Snapshot des frais actuels de la filière — protège les données existantes des futures modifications
        inscription.setFraisInscription(classe.getFiliere().getFraisInscription());
        inscription.setFraisScolarite(classe.getFiliere().getFraisScolarite());
        return inscriptionRepository.save(inscription);
    }

    /**
     * Réinscription par lot : inscrit plusieurs étudiants déjà enregistrés dans une classe
     * pour une année scolaire (par défaut l'année sélectionnée).
     * Les étudiants déjà inscrits cette année sont ignorés et signalés.
     */
    @org.springframework.transaction.annotation.Transactional
    public java.util.Map<String, Object> inscrireEtudiantsBatch(List<Long> etudiantIds, Long classeId, Long anneeId) {
        if (etudiantIds == null || etudiantIds.isEmpty()) {
            throw new IllegalArgumentException("Aucun étudiant sélectionné");
        }
        Long annee = anneeId != null ? anneeId : anneeScolaireService.getAnneeCouranteId();
        List<Inscription> creees = new java.util.ArrayList<>();
        List<String> ignores = new java.util.ArrayList<>();
        for (Long etudiantId : etudiantIds) {
            try {
                creees.add(inscrireEtudiant(etudiantId, 0, null, classeId, annee));
            } catch (RuntimeException ex) {
                String nom = etudiantRepository.findById(etudiantId)
                        .map(e -> e.getPrenom() + " " + e.getNom()).orElse("#" + etudiantId);
                ignores.add(nom + " : " + ex.getMessage());
            }
        }
        return java.util.Map.of("inscrits", creees.size(), "ignores", ignores);
    }

    public Inscription modifierInscription(
            Long id, Long classeId, Long anneeId,
            String motifReduction, double montantReduction) {

        Inscription inscription = inscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable"));
        Classe classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new RuntimeException("Classe introuvable"));
        AnneeScolaire annee = anneeRepository.findById(anneeId)
                .orElseThrow(() -> new RuntimeException("Année introuvable"));

        if (inscriptionRepository.existsByEtudiantIdAndClasseIdAndAnneeScolaireIdAndIdNot(
                inscription.getEtudiant().getId(), classeId, annee.getId(), id)) {
            throw new RuntimeException("Cet étudiant est déjà inscrit dans cette classe pour cette année scolaire");
        }

        inscription.setClasse(classe);
        inscription.setAnneeScolaire(annee);
        inscription.setMontantReduction(montantReduction);
        inscription.setMotifReduction(motifReduction);
        return inscriptionRepository.save(inscription);
    }

    public void supprimerInscription(Long id) {
        retirerEtudiant(id, "Départ de l'établissement");
    }

    public Inscription retirerEtudiant(Long id, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif du départ est obligatoire");
        }
        Inscription inscription = inscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable"));
        inscription.setStatut("ABANDONNE");
        inscription.setMotifDepart(motif.trim());
        inscription.setDateDepart(LocalDate.now());
        return inscriptionRepository.save(inscription);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lecture — toutes filtrées par année scolaire active
    // ─────────────────────────────────────────────────────────────────────────

    /** Toutes les inscriptions de l'année active. */
    public List<Inscription> getAll() {
        return inscriptionRepository.findByAnneeScolaireId(anneeActiveId());
    }

    /** Toutes les inscriptions d'un étudiant (historique complet). */
    public List<Inscription> getAllEtudiant(Long etudiantId) {
        return inscriptionRepository.findByEtudiantId(etudiantId).stream()
                .sorted(java.util.Comparator.comparing(
                        (Inscription inscription) -> inscription.getAnneeScolaire().getDateDebut(),
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .toList();
    }

    /** Inscription unique par ID. */
    public Inscription getInscription(Long id) {
        return inscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable"));
    }

    /** Étudiants actifs d'une classe (année active, statut INSCRIT). */
    public List<Etudiant> getEtudiantsActifsParClasse(Long classeId) {
        return getEtudiantsParClasse(classeId);
    }

    /** Étudiants d'une classe pour l'année active. */
    public List<Etudiant> getEtudiantsParClasse(Long classeId) {
        return inscriptionRepository
                .findByClasseIdAndAnneeScolaireId(classeId, anneeActiveId())
                .stream().filter(i -> "INSCRIT".equals(i.getStatut()))
                .map(Inscription::getEtudiant).toList();
    }

    /** Étudiants d'une classe pour une année spécifique (pour rapports historiques). */
    public List<Etudiant> getEtudiantsParClasseEtAnnee(Long classeId, Long anneeId) {
        Classe classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new RuntimeException("Classe introuvable"));
        AnneeScolaire annee = anneeRepository.findById(anneeId)
                .orElseThrow(() -> new RuntimeException("Année introuvable"));
        return inscriptionRepository.findByClasseAndAnneeScolaire(classe, annee)
                .stream().map(Inscription::getEtudiant).toList();
    }

    // ─────────────────────────────────────────────────────────────────────────

    private Long anneeActiveId() {
        return anneeScolaireService.getAnneeCourante().getId();
    }
}
