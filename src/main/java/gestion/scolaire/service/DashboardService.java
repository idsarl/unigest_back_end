package gestion.scolaire.service;

import java.util.List;

import org.springframework.stereotype.Service;

import gestion.scolaire.dto.DashboardStatsDTO;
import gestion.scolaire.dto.EnseignantDashboardDTO;
import gestion.scolaire.dto.EvolutionInscriptionDTO;
import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.StatutSeance;
import gestion.scolaire.repository.AffectationRepository;
import gestion.scolaire.repository.AnneeScolaireRepository;
import gestion.scolaire.repository.ClasseRepository;
import gestion.scolaire.repository.EtudiantRepository;
import gestion.scolaire.repository.FiliereRepository;
import gestion.scolaire.repository.InscriptionRepository;
import gestion.scolaire.repository.SeanceRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final FiliereRepository filiereRepository;
    private final ClasseRepository classeRepository;
    private final EtudiantRepository etudiantRepository;
    private final InscriptionRepository inscriptionRepository;
    private final AnneeScolaireRepository anneeRepository;
    private final AffectationRepository affectationRepository;
    private final SeanceRepository seanceRepository;
    private final AnneeScolaireService anneeScolaireService;

    public DashboardStatsDTO getDashboardStats() {

        DashboardStatsDTO dto = new DashboardStatsDTO();

        // totaux globaux
        dto.setTotalFilieres(filiereRepository.count());
        dto.setTotalClasses(classeRepository.count());
        dto.setTotalEtudiants(etudiantRepository.count());
        dto.setTotalInscriptions(inscriptionRepository.count());
        dto.setTotalAnneesScolaires(anneeRepository.count());

        // inscriptions année courante
        long inscriptionsCourantes =
                inscriptionRepository.countByAnneeScolaireId(anneeScolaireService.getAnneeCouranteId());

        dto.setInscriptionsAnneeCourante(inscriptionsCourantes);

        // évolution annuelle
        // Nombre d'élèves inscrits (statut INSCRIT, élèves distincts) par année, dans l'ordre chronologique
        List<AnneeScolaire> annees = anneeRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(AnneeScolaire::getDateDebut,
                                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
                        .thenComparing(AnneeScolaire::getId))
                .toList();

        List<EvolutionInscriptionDTO> evolution = annees.stream()
                .map(a -> new EvolutionInscriptionDTO(
                        a.getLibelle(),
                        inscriptionRepository.findByAnneeScolaireId(a.getId()).stream()
                                .filter(i -> "INSCRIT".equals(i.getStatut()))
                                .map(i -> i.getEtudiant().getId()).distinct().count()
                ))
                .toList();

        dto.setEvolutionInscriptions(evolution);

        return dto;
    }

    public EnseignantDashboardDTO getEnseignantDashboard(Long enseignantId) {
        Long anneeId = anneeScolaireService.getAnneeCourante().getId();
        EnseignantDashboardDTO dto = new EnseignantDashboardDTO();
        dto.setTotalAffectations(affectationRepository.countByEnseignantIdAndAnneeScolaireId(enseignantId, anneeId));
        dto.setSeancesEffectuees(seanceRepository.countByEnseignantAndAnneeAndStatut(enseignantId, anneeId, StatutSeance.TERMINEE));
        dto.setTotalSeances(seanceRepository.countByEnseignantAndAnnee(enseignantId, anneeId));
        return dto;
    }
}
