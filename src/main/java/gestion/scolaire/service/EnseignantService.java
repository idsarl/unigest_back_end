package gestion.scolaire.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import gestion.scolaire.dto.EnseignantProfilDTO;
import gestion.scolaire.model.Affectation;
import gestion.scolaire.model.Enseignant;
import gestion.scolaire.model.Role;
import gestion.scolaire.model.Seance;
import gestion.scolaire.repository.AffectationRepository;
import gestion.scolaire.repository.EnseignantRepository;
import gestion.scolaire.repository.SeanceRepository;

@Service
public class EnseignantService {

    @Autowired
    private EnseignantRepository enseignantRepository;
    @Autowired
    private AffectationRepository affectationRepository;
    @Autowired
    private SeanceRepository seanceRepository;
    @Autowired
    private AnneeScolaireService anneeScolaireService;

    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private EmailService emailService;

    // Créer
    public Enseignant creerEnseignant(Enseignant enseignant) {
        // if (enseignant.getPassword() == null || enseignant.getPassword().isBlank()) {
        //     throw new ResponseStatusException(
        //             HttpStatus.BAD_REQUEST,
        //             "Le mot de passe est obligatoire"
        //     );
        // }

        if (enseignant.getEmail() != null && !enseignant.getEmail().isBlank()
                && enseignantRepository.existsByEmail(enseignant.getEmail())) {
            throw new RuntimeException("Un enseignant avec cet email existe déjà");
        }

        String rawPassword = "123456";
        enseignant.setPassword(passwordEncoder.encode(rawPassword));
        enseignant.setRole(Role.ENSEIGNANT);
        enseignant.setActif(true);
        
        Enseignant saved = enseignantRepository.save(enseignant);

        if (saved.getEmail() != null && !saved.getEmail().isBlank()) {
            envoyerMailCreation(saved, rawPassword);
        }

    return saved;

    }

	   private void envoyerMailCreation(Enseignant e, String tempPassword) {
    // 2. Construction du HTML
    String htmlContent = """
        <div style="font-family: sans-serif; padding: 20px;">
            <h2>Bienvenue sur Lyuni-Gest</h2>
            <p>Bonjour %s %s,</p>
            <p>Votre compte enseignant a été créé avec succès.</p>
            <div style="background: #f4f4f4; padding: 15px; border-radius: 5px;">
                <p><strong>Email :</strong> %s</p>
                <p><strong>Mot de passe temporaire :</strong> <span style="color: red;">%s</span></p>
            </div>
            <p><a href="https://lyuni-gest.com/" style="padding: 10px 20px; background: #007bff; color: white; text-decoration: none;">Accéder à la plateforme</a></p>
            <p>⚠️ <i>Veuillez changer votre mot de passe à la première connexion.</i></p>
        </div>
        """.formatted(e.getPrenom(), e.getNom(), e.getEmail(), tempPassword);

    // 3. Appel du service
    emailService.envoyerEmailHtml(e.getEmail(), "Création de votre compte - Accès plateforme", htmlContent);
}

    // Modifier
    public Enseignant modifierEnseignant(Long id, Enseignant data) {

        Enseignant enseignant = enseignantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Enseignant introuvable"));
        if (data.getPassword() != null) {
            String encodedPassword = passwordEncoder.encode(data.getPassword());
            enseignant.setPassword(encodedPassword);
        }
        if (data.getEmail() != null && !data.getEmail().isBlank()
                && enseignantRepository.existsByEmailAndIdNot(data.getEmail(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un enseignant avec cet email existe déjà");
        }
        enseignant.setNom(data.getNom());
        enseignant.setPrenom(data.getPrenom());
        enseignant.setEmail(data.getEmail());
        enseignant.setTelephone(data.getTelephone());
        enseignant.setSpecialite(data.getSpecialite());
        enseignant.setGenre(data.getGenre());

        return enseignantRepository.save(enseignant);
    }

    // Supprimer
    public void supprimerEnseignant(Long id) {
        enseignantRepository.deleteById(id);
    }

    // Trouver par ID
    public Enseignant getEnseignantById(Long id) {
        return enseignantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Enseignant introuvable"));
    }

    // Lister tous
    public List<Enseignant> getAllEnseignants() {
        return enseignantRepository.findAll();
    }

    // Profil complet : classes affectées + séances de l'année active
    public EnseignantProfilDTO getProfilEnseignant(Long enseignantId) {
        Long anneeId = anneeScolaireService.getAnneeCourante().getId();

        List<Affectation> affectations = affectationRepository
                .findByEnseignantIdAndAnneeScolaireId(enseignantId, anneeId);

        List<EnseignantProfilDTO.AffectationLigne> lignesAffectation = affectations.stream().map(a -> {
            EnseignantProfilDTO.AffectationLigne l = new EnseignantProfilDTO.AffectationLigne();
            l.setAffectationId(a.getId());
            l.setClasseNom(a.getClasse() != null ? a.getClasse().getNom() : "—");
            l.setFiliereNom(a.getClasse() != null && a.getClasse().getFiliere() != null
                    ? a.getClasse().getFiliere().getNom() : "—");
            l.setNiveauNom(a.getClasse() != null && a.getClasse().getFiliere() != null
                    && a.getClasse().getFiliere().getNiveau() != null
                    ? a.getClasse().getFiliere().getNiveau().getNom() : "—");
            l.setMatieres(a.getMatieres() != null
                    ? a.getMatieres().stream().map(m -> m.getNom()).collect(Collectors.toList())
                    : List.of());
            l.setAnneeScolaire(a.getAnneeScolaire() != null ? a.getAnneeScolaire().getLibelle() : "—");
            l.setDateCreation(a.getDateCreation() != null ? a.getDateCreation().toString() : "—");
            return l;
        }).collect(Collectors.toList());

        List<Seance> seances = seanceRepository.findByEnseignantIdAndAnneeId(enseignantId, anneeId);

        List<EnseignantProfilDTO.SeanceLigne> lignesSeance = seances.stream().map(s -> {
            EnseignantProfilDTO.SeanceLigne l = new EnseignantProfilDTO.SeanceLigne();
            l.setSeanceId(s.getId());
            l.setDate(s.getDate() != null ? s.getDate().toString() : "—");
            l.setHeureDebut(s.getHeureDebut() != null ? s.getHeureDebut().toString() : "—");
            l.setHeureFin(s.getHeureFin() != null ? s.getHeureFin().toString() : "—");
            l.setMatiere(s.getMatiere());
            l.setClasseNom(s.getAffectation() != null && s.getAffectation().getClasse() != null
                    ? s.getAffectation().getClasse().getNom() : "—");
            l.setStatut(s.getStatut() != null ? s.getStatut().name() : "—");
            l.setAnneeScolaire(s.getAnneeScolaire() != null ? s.getAnneeScolaire().getLibelle() : "—");
            return l;
        }).collect(Collectors.toList());

        EnseignantProfilDTO dto = new EnseignantProfilDTO();
        dto.setAffectations(lignesAffectation);
        dto.setSeances(lignesSeance);
        return dto;
    }
}
