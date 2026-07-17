package gestion.scolaire.security;

import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Role;
import gestion.scolaire.model.Utilisateur;
import gestion.scolaire.repository.EtudiantRepository;
import gestion.scolaire.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;

/**
 * Vérifie qu'un utilisateur authentifié (rôle PARENT ou ETUDIANT) ne peut
 * accéder qu'aux données qui le concernent. ADMIN/ENSEIGNANT/COMPTABLE
 * gardent l'accès existant (non restreint par cette classe).
 */
@Component
@RequiredArgsConstructor
public class AccessGuard {

    private static final Set<Role> STAFF = Set.of(Role.ADMIN, Role.ENSEIGNANT, Role.COMPTABLE);

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;

    public Utilisateur currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Non authentifié");
        }
        String login = authentication.getName();
        return utilisateurRepository.findByEmailOrTelephone(login, login)
                .orElseThrow(() -> new AccessDeniedException("Utilisateur introuvable"));
    }

    /** Le personnel (ADMIN/ENSEIGNANT/COMPTABLE) passe toujours ; un ETUDIANT
     *  doit être l'étudiant demandé ; un PARENT doit être son parent. */
    public void checkEtudiantAccess(Authentication authentication, Long etudiantId) {
        Utilisateur me = currentUser(authentication);
        if (STAFF.contains(me.getRole())) {
            return;
        }

        if (me.getRole() == Role.ETUDIANT) {
            if (me.getId().equals(etudiantId)) return;
            throw new AccessDeniedException("Accès refusé : cet étudiant ne vous concerne pas");
        }

        if (me.getRole() == Role.PARENT) {
            Etudiant etudiant = etudiantRepository.findById(etudiantId)
                    .orElseThrow(() -> new AccessDeniedException("Étudiant introuvable"));
            if (etudiant.getParent() != null && me.getId().equals(etudiant.getParent().getId())) return;
            throw new AccessDeniedException("Accès refusé : cet étudiant n'est pas lié à votre compte");
        }

        throw new AccessDeniedException("Accès refusé");
    }

    /** Le personnel passe toujours ; un PARENT doit être ce parent (lui-même). */
    public void checkParentAccess(Authentication authentication, Long parentId) {
        Utilisateur me = currentUser(authentication);
        if (STAFF.contains(me.getRole())) {
            return;
        }
        if (me.getRole() == Role.PARENT && me.getId().equals(parentId)) return;
        throw new AccessDeniedException("Accès refusé");
    }
}
