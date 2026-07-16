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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import gestion.scolaire.config.LoginRequest;
import gestion.scolaire.dto.UserView;
import gestion.scolaire.model.Role;
import gestion.scolaire.model.Utilisateur;
import gestion.scolaire.repository.UtilisateurRepository;
import gestion.scolaire.util.JwtUtil;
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

        // Rôles autorisés à utiliser l'application.
        if (user.getRole() != Role.ADMIN
                && user.getRole() != Role.ENSEIGNANT
                && user.getRole() != Role.COMPTABLE
                && user.getRole() != Role.PARENT
                && user.getRole() != Role.ETUDIANT) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès non autorisé pour ce rôle"));
        }

        Map<String, Object> authData = new HashMap<>();
        authData.put("token", jwtUtil.generateToken(user));
        authData.put("type", "Bearer");
        authData.put("nom", user.getNom());
        authData.put("prenom", user.getPrenom());
        authData.put("role", user.getRole().name());
        // Identifiant commun à tous les rôles, utilisé notamment par l'espace parent.
        authData.put("id", user.getId());

        // Retourner l'ID de l'enseignant pour le frontend
        if (user.getRole() == Role.ENSEIGNANT) {
            authData.put("enseignantId", user.getId());
        }

        if (user.getRole() == Role.PARENT) {
            authData.put("parentId", user.getId());
        }

        return ResponseEntity.ok(authData);
    }

    @GetMapping("/me")
    public ResponseEntity<UserView> getCurrentUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String login = authentication.getName();

        return userRepository
                .findProjectedByEmailOrTelephone(login, login)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}
