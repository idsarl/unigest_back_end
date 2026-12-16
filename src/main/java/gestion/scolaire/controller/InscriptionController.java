package gestion.scolaire.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Inscription;
import gestion.scolaire.security.AccessGuard;
import gestion.scolaire.service.InscriptionService;

@RestController
@RequestMapping("/api/inscriptions")
public class InscriptionController {

        @Autowired
        private InscriptionService inscriptionService;

        @Autowired
        private AccessGuard accessGuard;

        // 1️⃣ Inscrire un étudiant
        @PostMapping
        public ResponseEntity<Inscription> inscrireEtudiant(
                        @RequestParam Long etudiantId,
                        @RequestParam Long classeId,
                        @RequestParam Long anneeId,
                        @RequestParam double montantReduction,
                        @RequestParam String motifReduction) {

                return ResponseEntity.ok(
                                inscriptionService.inscrireEtudiant(
                                                etudiantId,
                                                montantReduction,
                                                motifReduction,
                                                classeId,
                                                anneeId));
        }

        // 2️⃣ Récupérer les inscriptions d'un étudiant
        @GetMapping("/etudiant/{id}")
        public ResponseEntity<List<Inscription>> getInscriptionsParEtudiant(@PathVariable Long id, Authentication authentication) {

                accessGuard.checkEtudiantAccess(authentication, id);

                return ResponseEntity.ok(inscriptionService.getAllEtudiant(id));
        }

        /** Réinscription par lot : { "etudiantIds": [..], "classeId": 1, "anneeId": 2 (optionnel) } */
        @PostMapping("/batch")
        public ResponseEntity<java.util.Map<String, Object>> inscrireBatch(
                        @RequestBody java.util.Map<String, Object> body) {
                @SuppressWarnings("unchecked")
                List<Number> ids = (List<Number>) body.get("etudiantIds");
                Long classeId = body.get("classeId") == null ? null : ((Number) body.get("classeId")).longValue();
                Long anneeId = body.get("anneeId") == null ? null : ((Number) body.get("anneeId")).longValue();
                if (classeId == null) {
                        throw new IllegalArgumentException("La classe est obligatoire");
                }
                List<Long> etudiantIds = ids == null ? List.of() : ids.stream().map(Number::longValue).toList();
                return ResponseEntity.ok(inscriptionService.inscrireEtudiantsBatch(etudiantIds, classeId, anneeId));
        }

        @GetMapping("/{classeId}/etudiants")
        public ResponseEntity<List<Etudiant>> getEtudiantsActifsParClasse(
                        @PathVariable Long classeId) {

                return ResponseEntity.ok(
                                inscriptionService.getEtudiantsActifsParClasse(classeId));
        }

        // 2️⃣ Récupérer une inscription
        @GetMapping("/{id}")
        public ResponseEntity<Inscription> getInscription(@PathVariable Long id) {

                return ResponseEntity.ok(inscriptionService.getInscription(id));
        }

        @GetMapping
        public ResponseEntity<List<Inscription>> getAllInscription() {
                return ResponseEntity.ok(inscriptionService.getAll());
        }

        // 3️⃣ Modifier une inscription
        @PutMapping("/{id}")
        public ResponseEntity<Inscription> modifierInscription(
                        @PathVariable Long id,
                        @RequestParam Long classeId,
                        @RequestParam Long anneeId,
                        @RequestParam String motifReduction,
                        @RequestParam double montantReduction) {

                return ResponseEntity.ok(
                                inscriptionService.modifierInscription(

                                                id,
                                                classeId,
                                                anneeId,
                                                motifReduction,
                                                montantReduction));
        }

        // 4️⃣ Supprimer une inscription
        @DeleteMapping("/{id}")
        public ResponseEntity<String> supprimerInscription(@PathVariable Long id) {

                inscriptionService.supprimerInscription(id);

                return ResponseEntity.ok("Inscription supprimée");
        }

        @PatchMapping("/{id}/retirer")
        public ResponseEntity<Inscription> retirerEtudiant(
                        @PathVariable Long id,
                        @RequestParam String motif) {
                return ResponseEntity.ok(inscriptionService.retirerEtudiant(id, motif));
        }

        // 5️⃣ Étudiants d'une classe
        @GetMapping("/classe/{classeId}")
        public ResponseEntity<List<Etudiant>> getEtudiantsParClasse(
                        @PathVariable Long classeId) {

                return ResponseEntity.ok(
                                inscriptionService.getEtudiantsParClasse(classeId));
        }

        // 6️⃣ Étudiants d'une classe pour une année
        @GetMapping("/classe/{classeId}/annee/{anneeId}")
        public ResponseEntity<List<Etudiant>> getEtudiantsParClasseEtAnnee(
                        @PathVariable Long classeId,
                        @PathVariable Long anneeId) {

                return ResponseEntity.ok(
                                inscriptionService.getEtudiantsParClasseEtAnnee(
                                                classeId,
                                                anneeId));
        }

}
