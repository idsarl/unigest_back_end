package gestion.scolaire.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import gestion.scolaire.dto.AjoutMatieresDTO;
import gestion.scolaire.model.Filiere;
import gestion.scolaire.repository.FiliereRepository;
import gestion.scolaire.service.AnneeScolaireService;
import gestion.scolaire.service.FiliereService;

@RestController
@RequestMapping("/api/filieres")
public class FiliereController {

    @Autowired
    private FiliereService filiereService;

    @Autowired
    private FiliereRepository filiereRepository;

    @Autowired
    private AnneeScolaireService anneeScolaireService;

    // 1️⃣ Ajouter une filière
    @PostMapping
    public ResponseEntity<Filiere> ajouterFiliere(@RequestParam String nom,@RequestParam Long niveauId, @RequestParam double fraisInscription, @RequestParam double fraisScolarite){
        return ResponseEntity.ok(filiereService.ajouterFiliere(nom,niveauId,fraisInscription,fraisScolarite));
    }

    // 2️⃣ Modifier une filière
    @PutMapping("/{id}")
    public ResponseEntity<Filiere> modifierFiliere(@PathVariable Long id,
                                                   @RequestParam(required = false) String nom,
                                                   @RequestParam(required = false) Boolean actif,
                                                   @RequestParam Long niveauId,
                                                   @RequestParam(required = false) double fraisInscription,
                                                   @RequestParam(required = false) double fraisScolarite
                                                ){
        return ResponseEntity.ok(filiereService.modifierFiliere(id, nom, actif,niveauId,fraisInscription,fraisScolarite));
    }
    

    // 3️⃣ Supprimer une filière
    @DeleteMapping("/{id}")
    public ResponseEntity<String> supprimerFiliere(@PathVariable Long id){
        filiereService.supprimerFiliere(id);
        return ResponseEntity.ok("Filière désactivée; les archives scolaires sont conservées");
    }

    // 4️⃣ Récupérer une filière par ID
    @GetMapping("/{id}")
    public ResponseEntity<Filiere> getFiliereById(@PathVariable Long id){
        return ResponseEntity.ok(filiereService.getFiliereById(id));
    }



    // 5️⃣ Lister toutes les filières
    @GetMapping
    public ResponseEntity<List<Filiere>> getAllFilieres(){
        return ResponseEntity.ok(filiereService.getAllFilieres());
    }

    // 6️⃣ Lister toutes les filières actives
    @GetMapping("/actives")
    public ResponseEntity<List<Filiere>> getFilieresActives(){
        return ResponseEntity.ok(filiereService.getFilieresActives());
    }

    // 7️⃣ Rechercher filières par nom
    @GetMapping("/recherche")
    public ResponseEntity<List<Filiere>> rechercherParNom(@RequestParam String nom){
        return ResponseEntity.ok(filiereService.rechercherParNom(nom));
    }

    @GetMapping("/par-niveau/{niveauId}")
public List<Filiere> getFilieresParNiveau(@PathVariable Long niveauId) {
    return filiereRepository.findByNiveauId(niveauId);
}


  /**
   * Propage les frais d'une filière aux inscriptions actives de l'année en cours.
   * Appelé uniquement si l'admin confirme le popup de confirmation côté frontend.
   */
  @PostMapping("/{id}/appliquer-frais")
  public ResponseEntity<Map<String, Object>> appliquerFrais(
          @PathVariable Long id,
          @RequestParam double fraisInscription,
          @RequestParam double fraisScolarite) {
      Long anneeId = anneeScolaireService.getAnneeCourante().getId();
      int count = filiereService.appliquerFraisAuxInscriptionsEnCours(id, fraisInscription, fraisScolarite, anneeId);
      Map<String, Object> response = new HashMap<>();
      response.put("message", count + " inscription(s) mise(s) à jour");
      response.put("count", count);
      return ResponseEntity.ok(response);
  }

  @PatchMapping("/{id}/actif")
public ResponseEntity<?> updateActifFiliere(
    @PathVariable Long id,
    @RequestBody Map<String, Boolean> body) {

    Filiere filiere = filiereRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Filière introuvable"));

    filiere.setActif(body.get("actif"));
    filiereRepository.save(filiere);

    // ✅ On renvoie une Map qui sera transformée en JSON : {"message": "..."}
    Map<String, String> response = new HashMap<>();
    response.put("message", "Statut filière mis à jour");
    return ResponseEntity.ok(response);
}
}
