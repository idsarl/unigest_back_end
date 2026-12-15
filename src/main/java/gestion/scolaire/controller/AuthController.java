package gestion.scolaire.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import gestion.scolaire.config.LoginRequest;
import gestion.scolaire.dto.ProfileUpdateRequest;
import gestion.scolaire.model.Role;
import gestion.scolaire.model.Utilisateur;
import gestion.scolaire.repository.UtilisateurRepository;
import gestion.scolaire.util.JwtUtil;
import gestion.scolaire.service.UtilisateurService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    @Autowired
    private UtilisateurRepository userRepository;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UtilisateurService utilisateurService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getLogin(),
                            loginRequest.getPassword()
                    )
            );
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Identifiants incorrects"));
        }

                Utilisateur user = userRepository.findByEmailOrTelephone(
                        loginRequest.getLogin(), loginRequest.getLogin()
                ).orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        Map<String, Object> authData = new HashMap<>();
        authData.put("token", jwtUtil.generateToken(user));
        authData.put("type", "Bearer");        
        // Ajout des infos utilisateur
        authData.put("id", user.getId());
        authData.put("nom", user.getNom());
        authData.put("prenom", user.getPrenom());
        authData.put("role", user.getRole().name());
        // Identifiant commun à tous les rôles, utilisé notamment par l'espace parent.
        authData.put("id", user.getId());

        if (user.getRole() == Role.ENSEIGNANT) {
            authData.put("enseignantId", user.getId());
        } else if (user.getRole() == Role.ETUDIANT) {
            authData.put("etudiantId", user.getId());
        }

        if (user.getRole() == Role.PARENT) {
            authData.put("parentId", user.getId());
        }

        return ResponseEntity.ok(authData);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String login = authentication.getName();

        return userRepository.findByEmailOrTelephone(login, login)
                .map(user -> ResponseEntity.ok(profileData(user, null)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateCurrentUser(
            Authentication authentication,
            @RequestBody ProfileUpdateRequest request) {
        Utilisateur user = utilisateurService.modifierProfil(authentication.getName(), request);
        String token = jwtUtil.generateToken(user);
        return ResponseEntity.ok(profileData(user, token));
    }

    private Map<String, Object> profileData(Utilisateur user, String token) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("nom", user.getNom());
        data.put("prenom", user.getPrenom());
        data.put("email", user.getEmail());
        data.put("telephone", user.getTelephone());
        data.put("role", user.getRole().name());
        if (token != null) data.put("token", token);
        return data;
    }
}
