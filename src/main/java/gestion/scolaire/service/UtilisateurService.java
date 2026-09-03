package gestion.scolaire.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import gestion.scolaire.model.Affectation;
import gestion.scolaire.model.Enseignant;
import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Parent;
import gestion.scolaire.model.Role;
import gestion.scolaire.model.Utilisateur;
import gestion.scolaire.dto.ProfileUpdateRequest;
import gestion.scolaire.repository.EnseignantRepository;
import gestion.scolaire.repository.ParentRepository;
import gestion.scolaire.repository.UtilisateurRepository;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UtilisateurService {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Ajouter un utilisateur générique
 public Utilisateur ajouterUtilisateur(Utilisateur user){

    if(utilisateurRepository.existsByEmail(user.getEmail())){
        throw new RuntimeException("Un utilisateur avec cet email existe déjà");
    }

    if(utilisateurRepository.existsByTelephone(user.getTelephone())){
        throw new RuntimeException("Un utilisateur avec ce téléphone existe déjà");
    }

    return utilisateurRepository.save(user);
}

    // Modifier un utilisateur
    public Utilisateur modifierUtilisateur(Long id, String nom, String prenom,
                                           String email, String telephone,
                                           String password, Boolean actif){
        Utilisateur user = utilisateurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        if(nom != null) user.setNom(nom);
        if(prenom != null) user.setPrenom(prenom);
        if(email != null) {
            if(utilisateurRepository.existsByEmailAndIdNot(email, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé par un autre utilisateur");
            }
            user.setEmail(email);
        }
        if(telephone != null) user.setTelephone(telephone);
        if(actif != null) user.setActif(actif);
        if(password != null && !password.isEmpty()) {
            log.info("Modification du mot de passe pour l'utilisateur ID {} ({})", id, user.getEmail());
            user.setPassword(passwordEncoder.encode(password));
        }

        Utilisateur savedUser = utilisateurRepository.save(user);
        log.info("Utilisateur mis à jour avec succès !");
        return savedUser;
    }

    public Utilisateur modifierProfil(String login, ProfileUpdateRequest request) {
        Utilisateur user = utilisateurRepository.findByEmailOrTelephone(login, login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        String nom = normalizeRequired(request.nom(), "Le nom est obligatoire");
        String prenom = normalizeRequired(request.prenom(), "Le prénom est obligatoire");
        String email = normalizeRequired(request.email(), "L’email est obligatoire").toLowerCase();
        String telephone = request.telephone() == null ? null : request.telephone().trim();

        if (utilisateurRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }
        if (telephone != null && !telephone.isBlank()
                && utilisateurRepository.existsByTelephoneAndIdNot(telephone, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce téléphone est déjà utilisé");
        }

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.newPassword().length() < 6) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Le nouveau mot de passe doit contenir au moins 6 caractères");
            }
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe actuel incorrect");
            }
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }

        user.setNom(nom);
        user.setPrenom(prenom);
        user.setEmail(email);
        user.setTelephone(telephone == null || telephone.isBlank() ? null : telephone);
        return utilisateurRepository.save(user);
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    // Supprimer un utilisateur
    public void supprimerUtilisateur(Long id){
        utilisateurRepository.deleteById(id);
    }

    // Récupérer un utilisateur par ID
    public Utilisateur getUtilisateurById(Long id){
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    // Récupérer tous les utilisateurs par rôle
    public List<Utilisateur> getUtilisateursParRole(Role role){
        return utilisateurRepository.findByRole(role);
    }

    // Récupérer un utilisateur par email
    public Utilisateur getUtilisateurByEmail(String email){
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    // --- Parent spécifique ---
    public List<Etudiant> getEnfants(Long parentId){
        Parent parent = parentRepository.findById(parentId)
                .orElseThrow(() -> new RuntimeException("Parent introuvable"));
        return parent.getEnfants();
    }

    // --- Enseignant spécifique ---
    public List<Affectation> getAffectations(Long enseignantId){
        Enseignant enseignant = enseignantRepository.findById(enseignantId)
                .orElseThrow(() -> new RuntimeException("Enseignant introuvable"));
        return enseignant.getAffectations();
    }
}
