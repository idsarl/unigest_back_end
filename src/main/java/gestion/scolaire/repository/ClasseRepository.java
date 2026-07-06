package gestion.scolaire.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import gestion.scolaire.model.Classe;
import gestion.scolaire.model.Filiere;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    List<Classe> findByFiliere(Filiere filiere);

    boolean existsByNomIgnoreCaseAndFiliereId(String nom, Long filiereId);

    boolean existsByNomIgnoreCaseAndFiliereIdAndIdNot(String nom, Long filiereId, Long id);
}
