package gestion.scolaire.repository;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import gestion.scolaire.model.Etudiant;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    @Query("SELECT DISTINCT i.etudiant FROM Inscription i WHERE i.classe.id = :classeId AND i.anneeScolaire.id = :anneeId AND i.statut = 'INSCRIT'")
    List<Etudiant> findByClasseAndAnneeActive(@Param("classeId") Long classeId, @Param("anneeId") Long anneeId);

    @Query("SELECT DISTINCT i.etudiant FROM Inscription i WHERE i.anneeScolaire.id = :anneeId AND i.statut = 'INSCRIT'")
    List<Etudiant> findAllInscritsParAnnee(@Param("anneeId") Long anneeId);

    @Query("SELECT e FROM Etudiant e WHERE NOT EXISTS (SELECT i FROM Inscription i WHERE i.etudiant = e AND i.anneeScolaire.id = :anneeId AND i.statut = 'INSCRIT')")
    List<Etudiant> findNonInscritsParAnnee(@Param("anneeId") Long anneeId);

    List<Etudiant> findByParentId(Long parentId);

    Optional<Etudiant> findByMatricule(String matricule);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByTelephone(String telephone);

    boolean existsByTelephoneAndIdNot(String telephone, Long id);
}
