package gestion.scolaire.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gestion.scolaire.model.Filiere;
import gestion.scolaire.model.Inscription;
import gestion.scolaire.model.Matiere;
import gestion.scolaire.model.Niveau;
import gestion.scolaire.repository.FiliereRepository;
import gestion.scolaire.repository.InscriptionRepository;
import gestion.scolaire.service.AnneeScolaireService;
import gestion.scolaire.repository.MatiereRepository;
import gestion.scolaire.repository.NiveauRepository;

@Service
public class FiliereService {

    @Autowired
    private FiliereRepository filiereRepository;

    @Autowired
    private NiveauRepository niveauRepository;
    @Autowired
    private MatiereRepository matiereRepository;
    @Autowired
    private InscriptionRepository inscriptionRepository;

    @Autowired
    private AnneeScolaireService anneeScolaireService;

    // Ajouter une filière
    // Ajouter une filière liée à un niveau
    public Filiere ajouterFiliere(String nom, Long niveauId,double fraisInscription, double fraisScolarite) {
        // On récupère le niveau parent
        Niveau niveau = niveauRepository.findById(niveauId)
                .orElseThrow(() -> new RuntimeException("Niveau introuvable avec l'ID : " + niveauId));

        if (filiereRepository.existsByNomIgnoreCaseAndNiveauId(nom, niveauId)) {
            throw new RuntimeException("Une filière avec ce nom existe déjà dans ce niveau");
        }

        Filiere filiere = new Filiere();
        filiere.setNom(nom);
        filiere.setActif(true);
        filiere.setFraisInscription(fraisInscription);
        filiere.setFraisScolarite(fraisScolarite);
        filiere.setNiveau(niveau); // On lie la filière au niveau

        return filiereRepository.save(filiere);
    }

    // Modifier une filière
    public Filiere modifierFiliere(Long id, String nom, Boolean actif, Long niveauId, double fraisInscription, double fraisScolarite) {
        Filiere filiere = filiereRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Filière introuvable"));

        if (nom != null) {
            Long targetNiveauId = niveauId != null ? niveauId : filiere.getNiveau().getId();
            if (filiereRepository.existsByNomIgnoreCaseAndNiveauIdAndIdNot(nom, targetNiveauId, id)) {
                throw new RuntimeException("Une filière avec ce nom existe déjà dans ce niveau");
            }
            filiere.setNom(nom);
        }
        if (actif != null)
            filiere.setActif(actif);
        if (fraisInscription != 0)
            filiere.setFraisInscription(fraisInscription);
        if (fraisScolarite != 0)
            filiere.setFraisScolarite(fraisScolarite);

        // Si on change le niveau de la filière
        if (niveauId != null) {
            Niveau niveau = niveauRepository.findById(niveauId)
                    .orElseThrow(() -> new RuntimeException("Niveau introuvable"));
            filiere.setNiveau(niveau);
        }

        return filiereRepository.save(filiere);
    }

    // Supprimer une filière
    public void supprimerFiliere(Long id) {
        Filiere filiere = getFiliereById(id);
        filiere.setActif(false);
        filiereRepository.save(filiere);
    }



    // Récupérer une filière par ID
    public Filiere getFiliereById(Long id) {
        return filiereRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Filière introuvable"));
    }

    // Récupérer toutes les filières
    public List<Filiere> getAllFilieres() {
        Long anneeId = anneeScolaireService.getAnneeCourante().getId();
        List<Long> filiereIds = inscriptionRepository.findByAnneeScolaireId(anneeId).stream()
                .filter(i -> "INSCRIT".equals(i.getStatut()))
                .map(i -> i.getClasse().getFiliere().getId()).distinct().toList();
        return filiereRepository.findAllById(filiereIds);
    }

    // Récupérer toutes les filières actives
    public List<Filiere> getFilieresActives() {
        return getAllFilieres().stream().filter(Filiere::isActif).toList();
    }

    // Rechercher filières par nom
    public List<Filiere> rechercherParNom(String nom) {
        return filiereRepository.findByNomContainingIgnoreCase(nom);
    }

    /**
     * Propage les nouveaux frais à toutes les inscriptions actives de la filière
     * pour l'année scolaire donnée. Déclenché uniquement si l'admin le confirme via popup.
     */
    @Transactional
    public int appliquerFraisAuxInscriptionsEnCours(Long filiereId, double fraisInscription, double fraisScolarite, Long anneeId) {
        List<Inscription> inscriptions = inscriptionRepository.findActivesByFiliereAndAnnee(filiereId, anneeId);
        for (Inscription insc : inscriptions) {
            insc.setFraisInscription(fraisInscription);
            insc.setFraisScolarite(fraisScolarite);
        }
        inscriptionRepository.saveAll(inscriptions);
        return inscriptions.size();
    }
}
