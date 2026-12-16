package gestion.scolaire.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.repository.AnneeScolaireRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnneeScolaireService {

    @Autowired
    private AnneeScolaireRepository anneeScolaireRepository;

    // Créer une année scolaire
    @Transactional
    public AnneeScolaire creerAnnee(AnneeScolaire annee) {

        if (annee.getDateDebut() != null && annee.getDateFin() != null
                && !annee.getDateDebut().isBefore(annee.getDateFin())) {
            throw new RuntimeException("La date de début doit être antérieure à la date de fin");
        }
        if (annee.getLibelle() != null
                && anneeScolaireRepository.findByLibelle(annee.getLibelle()).isPresent()) {
            throw new RuntimeException("Une année scolaire avec ce libellé existe déjà");
        }

        // 🔴 Désactiver toutes les années existantes
        if (annee.isActive()) {
            desactiverToutesLesAnnees();
        }

       annee.setDateAjout(LocalDate.now());

        return anneeScolaireRepository.save(annee);
    }

    // Modifier une année scolaire
    @Transactional
    public AnneeScolaire modifierAnnee(Long id, AnneeScolaire data) {

        AnneeScolaire annee = anneeScolaireRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Année scolaire introuvable"));

        if (data.getDateDebut() != null && data.getDateFin() != null
                && !data.getDateDebut().isBefore(data.getDateFin())) {
            throw new RuntimeException("La date de début doit être antérieure à la date de fin");
        }
        if (data.getLibelle() != null) {
            anneeScolaireRepository.findByLibelle(data.getLibelle())
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> { throw new RuntimeException("Une année scolaire avec ce libellé existe déjà"); });
        }

        if (data.getLibelle() != null) annee.setLibelle(data.getLibelle());
        if (data.getDateDebut() != null) annee.setDateDebut(data.getDateDebut());
        if (data.getDateFin() != null) annee.setDateFin(data.getDateFin());

        if (data.isActive() && !annee.isActive()) {
            desactiverToutesLesAnnees();
            annee.setActive(true);
        }

        return anneeScolaireRepository.save(annee);
    }

    // Supprimer
    public void supprimerAnnee(Long id) {
        anneeScolaireRepository.deleteById(id);
    }

    // Trouver par ID
    public AnneeScolaire getAnneeById(Long id) {
        return anneeScolaireRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Année scolaire introuvable"));
    }

    // Lister toutes les années
   public List<AnneeScolaire> getAllAnnees() {
    return anneeScolaireRepository.findAll(
        Sort.by(Sort.Direction.DESC, "dateAjout")
    );
}

    // Récupérer l'année active
    public AnneeScolaire getAnneeActive() {
        return anneeScolaireRepository.findByActiveTrue()
                .orElseThrow(() -> new RuntimeException("Aucune année scolaire active"));
    }

    /** En-tête HTTP envoyé par le front pour indiquer l'année scolaire sélectionnée. */
    public static final String HEADER_ANNEE = "X-Annee-Id";

    /**
     * Année scolaire « de travail » de la requête courante :
     * celle choisie dans le sélecteur du front (en-tête X-Annee-Id),
     * sinon l'année active (tâches planifiées, appels sans en-tête).
     */
    public AnneeScolaire getAnneeCourante() {
        Long id = getAnneeIdDepuisRequete();
        if (id != null) {
            return anneeScolaireRepository.findById(id).orElseGet(this::getAnneeActive);
        }
        return getAnneeActive();
    }

    public Long getAnneeCouranteId() {
        return getAnneeCourante().getId();
    }

    private Long getAnneeIdDepuisRequete() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs)) {
            return null;
        }
        String valeur = attrs.getRequest().getHeader(HEADER_ANNEE);
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Activer une année scolaire
    @Transactional
    public AnneeScolaire activerAnnee(Long id) {
        AnneeScolaire annee = anneeScolaireRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Année scolaire introuvable"));

        desactiverToutesLesAnnees();
        annee.setActive(true);

        return anneeScolaireRepository.save(annee);
    }

    // Desactiver une année scolaire
    @Transactional
    public AnneeScolaire desactiverAnnee(Long id) {

        AnneeScolaire annee = anneeScolaireRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Année scolaire introuvable"));

        if (annee.isActive()) {
            throw new RuntimeException("Activez d'abord une autre année scolaire");
        }
        annee.setActive(false);

        return anneeScolaireRepository.save(annee);
    }

    // Désactiver toutes les années
    private void desactiverToutesLesAnnees() {

        List<AnneeScolaire> annees = anneeScolaireRepository.findAll();

        for (AnneeScolaire a : annees) {
            a.setActive(false);
        }

        anneeScolaireRepository.saveAll(annees);
    }

}
