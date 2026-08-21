package gestion.scolaire.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import gestion.scolaire.dto.ParentProfilDTO;
import gestion.scolaire.dto.PaiementResumeDTO;
import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Inscription;
import gestion.scolaire.model.Note;
import gestion.scolaire.model.Parent;
import gestion.scolaire.model.Role;
import gestion.scolaire.repository.EtudiantRepository;
import gestion.scolaire.repository.InscriptionRepository;
import gestion.scolaire.repository.NoteRepository;
import gestion.scolaire.repository.ParentRepository;

@Service
public class ParentService {

    @Autowired
    private ParentRepository parentRepository;
    @Autowired
    private EtudiantRepository etudiantRepository;
    @Autowired
    private InscriptionRepository inscriptionRepository;
    @Autowired
    private NoteRepository noteRepository;
    @Autowired
    private AnneeScolaireService anneeScolaireService;
    @Autowired
    private PaiementService paiementService;
    @Autowired
    private EmailService emailService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Créer un parent
    public Parent creerParent(Parent parent) {
        if (parent.getPassword() == null || parent.getPassword().isBlank()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire");
        }
        if ((parent.getEmail() == null || parent.getEmail().isBlank()) &&
            (parent.getTelephone() == null || parent.getTelephone().isBlank())) {
            throw new IllegalArgumentException("L'identifiant de connexion (email ou téléphone) est obligatoire");
        }

        String rawPassword = parent.getPassword();
        String encodedPassword = passwordEncoder.encode(rawPassword);

        parent.setRole(Role.PARENT);
        parent.setActif(true);
        parent.setTelephone(parent.getTelephone());
        parent.setAdresse(parent.getAdresse());
        parent.setNom(parent.getNom());
        parent.setPrenom(parent.getPrenom());
        parent.setPassword(encodedPassword);

        Parent saved = parentRepository.save(parent);
        if (parent.getEmail() != null && !parent.getEmail().isBlank()) {
            envoyerMailCreation(saved, rawPassword);
        }

        return saved;
    }

    private void envoyerMailCreation(Parent e, String rawPassword) {
        // 2. Construction du HTML
        String htmlContent = """
                <div style="font-family: sans-serif; padding: 20px;">
                    <h2>Bienvenue sur Lyuni-Gest</h2>
                    <p>Bonjour %s %s,</p>
                    <p>Votre compte parent a été créé avec succès.</p>
                    <div style="background: #f4f4f4; padding: 15px; border-radius: 5px;">
                        <p><strong>Identifiant :</strong> %s</p>
                        <p><strong>Mot de passe :</strong> <span style="color: #007bff;">%s</span></p>
                    </div>
                    <p><a href="https://lyuni-gest.com/" style="padding: 10px 20px; background: #007bff; color: white; text-decoration: none;">Accéder à la plateforme</a></p>
                    <p>⚠️ <i>Veuillez changer votre mot de passe à la première connexion.</i></p>
                </div>
                """
                .formatted(e.getPrenom(), e.getNom(), e.getEmail() != null && !e.getEmail().isBlank() ? e.getEmail() : e.getTelephone(), rawPassword);

        // 3. Appel du service
        emailService.envoyerEmailHtml(e.getEmail(), "Création de votre compte - Accès plateforme mobile", htmlContent);
    }

    // Modifier un parent
    public Parent modifierParent(Long id, Parent data) {

        Parent parent = parentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Parent introuvable"));

        parent.setNom(data.getNom());
        parent.setPrenom(data.getPrenom());
        parent.setEmail(data.getEmail());
        parent.setTelephone(data.getTelephone());
        parent.setAdresse(data.getAdresse());

        return parentRepository.save(parent);
    }

    // Supprimer
    public void supprimerParent(Long id) {
        parentRepository.deleteById(id);
    }

    // Trouver par ID
    public Parent getParentById(Long id) {
        return parentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Parent introuvable"));
    }

    // Lister tous les parents
    public List<Parent> getAllParents() {
        return parentRepository.findAll();
    }

    public ParentProfilDTO getProfilParent(Long parentId) {
        AnneeScolaire anneeActive = anneeScolaireService.getAnneeActive();
        List<Etudiant> enfants = etudiantRepository.findByParentId(parentId);

        List<ParentProfilDTO.EnfantDTO> enfantDTOs = enfants.stream().map(etudiant -> {
            ParentProfilDTO.EnfantDTO dto = new ParentProfilDTO.EnfantDTO();
            dto.setEtudiantId(etudiant.getId());
            dto.setNom(etudiant.getNom());
            dto.setPrenom(etudiant.getPrenom());
            dto.setMatricule(etudiant.getMatricule());

            // Inscription de l'année active
            List<Inscription> inscriptions = inscriptionRepository.findByEtudiantId(etudiant.getId());
            Inscription inscriptionActive = inscriptions.stream()
                    .filter(i -> anneeActive != null && anneeActive.getId().equals(i.getAnneeScolaire().getId()))
                    .findFirst().orElse(null);

            if (inscriptionActive != null) {
                dto.setClasseNom(inscriptionActive.getClasse().getNom());
                dto.setFiliereNom(inscriptionActive.getClasse().getFiliere().getNom());
                dto.setNiveauNom(inscriptionActive.getClasse().getFiliere().getNiveau() != null
                        ? inscriptionActive.getClasse().getFiliere().getNiveau().getNom() : "");
                dto.setStatutInscription(inscriptionActive.getStatut() != null
                        ? inscriptionActive.getStatut() : "");
                dto.setAnneeScolaire(inscriptionActive.getAnneeScolaire().getLibelle());

                // Finances
                PaiementResumeDTO resume = paiementService.calculerResume(inscriptionActive);
                dto.setFraisTotal(resume.getTotalNet());
                dto.setTotalPaye(resume.getTotalPaye());
                dto.setResteAPayer(resume.getResteAPayer());
                dto.setStatutPaiement(resume.getStatutPaiement());
            } else {
                dto.setClasseNom("—");
                dto.setFiliereNom("—");
                dto.setNiveauNom("—");
                dto.setStatutInscription("NON_INSCRIT");
                dto.setAnneeScolaire(anneeActive != null ? anneeActive.getLibelle() : "—");
            }

            // Notes de l'année active
            List<Note> notes = anneeActive != null
                    ? noteRepository.findByEtudiantIdAndAnneeScolaireId(etudiant.getId(), anneeActive.getId())
                    : new ArrayList<>();

            dto.setNotes(notes.stream().map(n -> {
                ParentProfilDTO.NoteLigneDTO ligne = new ParentProfilDTO.NoteLigneDTO();
                ligne.setNoteId(n.getId());
                ligne.setMatiere(n.getMatiere() != null ? n.getMatiere().getNom() : "—");
                ligne.setValeur(n.getValeur());
                ligne.setCoefficient(n.getCoefficient());
                ligne.setTypeNote(n.getType() != null ? n.getType().name() : "");
                ligne.setTypePeriode(n.getTypePeriode() != null ? n.getTypePeriode().name() : "");
                ligne.setPeriode(n.getPeriode() != null ? n.getPeriode() : 0);
                ligne.setDateEvaluation(n.getDateEvaluation() != null ? n.getDateEvaluation().toString() : "");
                return ligne;
            }).collect(Collectors.toList()));

            return dto;
        }).collect(Collectors.toList());

        ParentProfilDTO profil = new ParentProfilDTO();
        profil.setEnfants(enfantDTOs);
        return profil;
    }
}
