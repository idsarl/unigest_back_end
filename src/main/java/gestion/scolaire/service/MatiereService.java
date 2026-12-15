package gestion.scolaire.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import gestion.scolaire.model.Matiere;
import gestion.scolaire.repository.MatiereRepository;

@Service
public class MatiereService {

    @Autowired
    private MatiereRepository matiereRepository;


    // Ajouter une matière
    public Matiere ajouterMatiere(Matiere matiere) {
        if (matiere.getNom() != null && matiereRepository.existsByNomIgnoreCase(matiere.getNom())) {
            throw new RuntimeException("Une matière avec ce nom existe déjà");
        }
        return matiereRepository.save(matiere);
    }

    // Modifier une matière
    public Matiere modifierMatiere(Long id, Matiere matiere) {
        Matiere m = matiereRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Matière introuvable"));
        if (matiere.getNom() != null
                && matiereRepository.existsByNomIgnoreCaseAndIdNot(matiere.getNom(), id)) {
            throw new RuntimeException("Une matière avec ce nom existe déjà");
        }
        m.setNom(matiere.getNom());

        return matiereRepository.save(m);
    }

    // Supprimer une matière
    public void supprimerMatiere(Long id){
        matiereRepository.deleteById(id);
    }

    // Récupérer une matière par ID
    public Matiere getMatiereById(Long id){
        return matiereRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Matière introuvable"));
    }

    // Récupérer toutes les matières
    public List<Matiere> getAllMatieres(){
        return matiereRepository.findAll();
    }

    // Rechercher matières par nom
    public List<Matiere> rechercherParNom(String nom){
        return matiereRepository.findByNomContainingIgnoreCase(nom);
    }
}
