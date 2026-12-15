package gestion.scolaire.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.Classe;
import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Inscription;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {
    List<Inscription> findByClasseAndAnneeScolaire(Classe classe, AnneeScolaire anneeScolaire);

    List<Inscription> findByEtudiant(Etudiant etudiant);

    List<Inscription> findByClasseId(Long classeId);

    long countByAnneeScolaireActiveTrue();

    long countByAnneeScolaireId(Long anneeId);

    List<Inscription> findByEtudiantId(Long etudiantId);

    boolean existsByEtudiantIdAndAnneeScolaireIdAndStatut(Long etudiantId, Long anneeId, String statut);

    java.util.Optional<Inscription> findFirstByEtudiantIdAndAnneeScolaireIdAndStatut(
            Long etudiantId, Long anneeScolaireId, String statut);

    List<Inscription> findByAnneeScolaireId(Long anneeId);

    List<Inscription> findByClasseIdAndAnneeScolaireId(Long classeId, Long anneeId);

    @Query("""
            SELECT i
            FROM Inscription i
            WHERE i.classe.id = :classeId
            AND i.anneeScolaire.active = true
            AND i.statut = 'INSCRIT'
            """)
    List<Inscription> findEtudiantsActifsByClasse(Long classeId);

    @Query("""
            SELECT count(i)
            FROM Inscription i
            WHERE i.classe.id = :classeId
            AND i.anneeScolaire.active = true
            AND i.statut = 'INSCRIT'
            """)
    long countEtudiantsActifsByClasse(Long classeId);

    boolean existsByEtudiantIdAndClasseIdAndAnneeScolaireId(
            Long etudiantId, Long classeId, Long anneeScolaireId);

    boolean existsByEtudiantIdAndClasseIdAndAnneeScolaireIdAndIdNot(
            Long etudiantId, Long classeId, Long anneeScolaireId, Long id);

    // Inscriptions d'un étudiant pour toutes les années sauf l'année courante (pour calcul arriérés)
    @Query("SELECT i FROM Inscription i WHERE i.etudiant.id = :etudiantId AND i.anneeScolaire.id != :anneeId")
    List<Inscription> findByEtudiantIdAndAnneeScolaireIdNot(@Param("etudiantId") Long etudiantId,
                                                             @Param("anneeId") Long anneeId);

    // Inscriptions actives d'une filière pour une année donnée (pour propagation des frais)
    @Query("""
            SELECT i FROM Inscription i
            WHERE i.classe.filiere.id = :filiereId
            AND i.anneeScolaire.id = :anneeId
            AND i.statut = 'INSCRIT'
            """)
    List<Inscription> findActivesByFiliereAndAnnee(@Param("filiereId") Long filiereId,
                                                    @Param("anneeId") Long anneeId);
}
