package gestion.scolaire.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import gestion.scolaire.model.Seance;
import gestion.scolaire.model.StatutSeance;

@Repository
public interface SeanceRepository extends JpaRepository<Seance, Long> {

    // ── Sans filtre année (conservés pour compatibilité interne) ──────────────
    List<Seance> findByAffectationId(Long affectationId);
    List<Seance> findByDate(LocalDate date);
    List<Seance> findByAffectationIdAndDate(Long affectationId, LocalDate date);

    // Séances par enseignant et date
    @Query("SELECT s FROM Seance s WHERE s.affectation.enseignant.id = :enseignantId AND s.date = :date")
    List<Seance> findByAffectationEnseignantIdAndDate(@Param("enseignantId") Long enseignantId, @Param("date") LocalDate date);

    List<Seance> findByAffectationEnseignantIdAndDateAndAnneeScolaireId(
            Long enseignantId, LocalDate date, Long anneeScolaireId);

    // Séances en cours
    List<Seance> findByStatut(StatutSeance statut);

    @Query("SELECT s FROM Seance s WHERE s.affectation.classe.id = :classeId AND s.date = :date")
    List<Seance> findByAffectationClasseIdAndDate(
            @Param("classeId") Long classeId,
            @Param("date") LocalDate date);

    // ── Filtrés par année scolaire ────────────────────────────────────────────
    List<Seance> findByAnneeScolaireId(Long anneeId);

    List<Seance> findByStatutAndAnneeScolaireId(StatutSeance statut, Long anneeId);

    @Query("SELECT s FROM Seance s WHERE s.statut = :statut AND (s.date < :date OR (s.date = :date AND s.heureFin < :time))")
    List<Seance> findPastSeancesByStatut(
            @Param("statut") StatutSeance statut,
            @Param("date") LocalDate date,
            @Param("time") LocalTime time);

    // ── Compteurs pour dashboard enseignant ───────────────────────────────────
    @Query("SELECT COUNT(s) FROM Seance s WHERE s.affectation.enseignant.id = :enseignantId AND s.anneeScolaire.id = :anneeId")
    long countByEnseignantAndAnnee(@Param("enseignantId") Long enseignantId, @Param("anneeId") Long anneeId);

    @Query("SELECT COUNT(s) FROM Seance s WHERE s.affectation.enseignant.id = :enseignantId AND s.anneeScolaire.id = :anneeId AND s.statut = :statut")
    long countByEnseignantAndAnneeAndStatut(@Param("enseignantId") Long enseignantId, @Param("anneeId") Long anneeId, @Param("statut") StatutSeance statut);

    @Query("SELECT s FROM Seance s WHERE s.affectation.enseignant.id = :enseignantId AND s.anneeScolaire.id = :anneeId ORDER BY s.date DESC, s.heureDebut DESC")
    List<Seance> findByEnseignantIdAndAnneeId(@Param("enseignantId") Long enseignantId, @Param("anneeId") Long anneeId);
}
