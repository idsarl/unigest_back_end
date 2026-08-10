package gestion.scolaire.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import gestion.scolaire.model.Admin;
import gestion.scolaire.model.Role;
import gestion.scolaire.repository.AdminRepository;
import gestion.scolaire.repository.UtilisateurRepository;
import java.util.List;


@Service
public class AdminService {

    @Autowired
     AdminRepository adminRepository;

     @Autowired
    private PasswordEncoder passwordEncoder; // Injecte le bean BCrypt

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private EmailService emailService;

    public Admin creer(Admin admin){

      // 1. Vérifications d'existence (globales, tous rôles confondus)
        if (admin.getEmail() != null && !admin.getEmail().isBlank()
                && utilisateurRepository.existsByEmail(admin.getEmail())) {
            throw new IllegalArgumentException("Cet email est déjà utilisé par un autre compte");
        }

        if (admin.getTelephone() != null && !admin.getTelephone().isBlank()
                && utilisateurRepository.existsByTelephone(admin.getTelephone())) {
            throw new IllegalArgumentException("Ce numéro de téléphone est déjà utilisé par un autre compte");
        }

        // 2. Attribution du rôle
        admin.setRole(Role.ADMIN);

        // 3. HACHAGE du mot de passe (L'étape manquante)
        String rawPassword = admin.getPassword();
        String encodedPassword = passwordEncoder.encode(rawPassword);
        admin.setPassword(encodedPassword);

        Admin saved = adminRepository.save(admin);

        if (saved.getEmail() != null && !saved.getEmail().isBlank()) {
            try {
                envoyerMailCreation(saved, rawPassword);
            } catch (Exception ex) {
                // Ne pas bloquer la creation du compte si l'envoi de mail echoue
                System.err.println("Erreur d'envoi de mail à l'admin : " + ex.getMessage());
            }
        }

        return saved;
    }

    private void envoyerMailCreation(Admin e, String rawPassword) {
        String htmlContent = """
                <div style="font-family: sans-serif; padding: 20px;">
                    <h2>Bienvenue sur Lyuni-Gest</h2>
                    <p>Bonjour %s %s,</p>
                    <p>Votre compte administrateur a été créé avec succès.</p>
                    <div style="background: #f4f4f4; padding: 15px; border-radius: 5px;">
                        <p><strong>Identifiant :</strong> %s</p>
                        <p><strong>Mot de passe :</strong> <span style="color: #007bff;">%s</span></p>
                    </div>
                    <p><a href="https://lyuni-gest.com/" style="padding: 10px 20px; background: #007bff; color: white; text-decoration: none;">Accéder à la plateforme</a></p>
                    <p>⚠️ <i>Veuillez changer votre mot de passe à la première connexion.</i></p>
                </div>
                """
                .formatted(e.getPrenom(), e.getNom(), e.getEmail(), rawPassword);

        emailService.envoyerEmailHtml(e.getEmail(), "Création de votre compte Administrateur - Accès plateforme", htmlContent);
    }

    public List<Admin> liste(){
        return adminRepository.findAll();
    }

    public Admin getById(Long id){
        return adminRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Admin introuvable"));
    }

    public Admin update(Long id, Admin admin){

        Admin existing = getById(id);
          if(admin.getPassword() != null){
         String encodedPassword = passwordEncoder.encode(admin.getPassword());
        existing.setPassword(encodedPassword);
     }

        if (admin.getEmail() != null && !admin.getEmail().isBlank()
                && utilisateurRepository.existsByEmailAndIdNot(admin.getEmail(), id)) {
            throw new IllegalArgumentException("Cet email est déjà utilisé par un autre compte");
        }
        if (admin.getTelephone() != null && !admin.getTelephone().isBlank()
                && utilisateurRepository.existsByTelephoneAndIdNot(admin.getTelephone(), id)) {
            throw new IllegalArgumentException("Ce numéro de téléphone est déjà utilisé par un autre compte");
        }

        existing.setNom(admin.getNom());
        existing.setPrenom(admin.getPrenom());
        existing.setEmail(admin.getEmail());
        existing.setTelephone(admin.getTelephone());

        return adminRepository.save(existing);
    }

    public void delete(Long id){
        adminRepository.deleteById(id);
    }
}