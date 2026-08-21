package gestion.scolaire.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import gestion.scolaire.dto.ParentProfilDTO;
import gestion.scolaire.model.Parent;
import gestion.scolaire.security.AccessGuard;
import gestion.scolaire.service.ParentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/parents")
@Tag(name = "Parents", description = "Gestion des parents d'étudiants")
public class ParentController {

    @Autowired
    private ParentService parentService;

    @Autowired
    private AccessGuard accessGuard;


    @Operation(summary = "Créer un parent",
            description = "Permet d'ajouter un nouveau parent dans le système")
    @ApiResponse(responseCode = "200", description = "Parent créé avec succès")
    @PostMapping
    public ResponseEntity<Parent> creerParent(@RequestBody Parent parent){

        return ResponseEntity.ok(parentService.creerParent(parent));
    }


    @Operation(summary = "Modifier un parent",
            description = "Met à jour les informations d'un parent")
    @PutMapping("/{id}")
    public ResponseEntity<Parent> modifierParent(
            @PathVariable Long id,
            @RequestBody Parent data){

        return ResponseEntity.ok(parentService.modifierParent(id, data));
    }


    @Operation(summary = "Supprimer un parent")
  @DeleteMapping("/{id}")
public ResponseEntity<Void> supprimerParent(@PathVariable Long id){
    parentService.supprimerParent(id);
    // On renvoie un statut 204 (No Content) sans corps de texte
    return ResponseEntity.noContent().build(); 
}


    @Operation(summary = "Récupérer un parent par ID")
    @GetMapping("/{id}")
    public ResponseEntity<Parent> getParentById(@PathVariable Long id, Authentication authentication){

        accessGuard.checkParentAccess(authentication, id);

        return ResponseEntity.ok(parentService.getParentById(id));
    }


    @Operation(summary = "Lister tous les parents")
    @GetMapping
    public ResponseEntity<List<Parent>> getAllParents(){

        return ResponseEntity.ok(parentService.getAllParents());
    }

    @Operation(summary = "Profil complet d'un parent (enfants, notes, finances)")
    @GetMapping("/{id}/profil")
    public ResponseEntity<ParentProfilDTO> getProfilParent(@PathVariable Long id){
        return ResponseEntity.ok(parentService.getProfilParent(id));
    }

}
