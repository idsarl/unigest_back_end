package gestion.scolaire.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import gestion.scolaire.model.Parent;
import gestion.scolaire.service.ParentService;
import gestion.scolaire.util.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/parents")
@Tag(name = "Parents", description = "Gestion des parents d'étudiants")
public class ParentController {

    @Autowired
    private ParentService parentService;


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

        verifierAccesPropreCompte(id, authentication);
        return ResponseEntity.ok(parentService.getParentById(id));
    }

    // Un PARENT ne peut consulter que sa propre fiche ; ADMIN a acces a toutes les fiches
    private void verifierAccesPropreCompte(Long parentId, Authentication authentication){
        if (authentication.getPrincipal() instanceof CustomUserDetails userDetails
                && userDetails.getRole() == gestion.scolaire.model.Role.PARENT
                && !userDetails.getId().equals(parentId)) {
            throw new AccessDeniedException("Vous ne pouvez consulter que votre propre fiche parent");
        }
    }


    @Operation(summary = "Lister tous les parents")
    @GetMapping
    public ResponseEntity<List<Parent>> getAllParents(){

        return ResponseEntity.ok(parentService.getAllParents());
    }

}
