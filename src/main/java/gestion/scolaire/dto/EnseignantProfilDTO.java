package gestion.scolaire.dto;

import java.util.List;
import lombok.Data;

@Data
public class EnseignantProfilDTO {

    private List<AffectationLigne> affectations;
    private List<SeanceLigne> seances;

    @Data
    public static class AffectationLigne {
        private Long affectationId;
        private String classeNom;
        private String filiereNom;
        private String niveauNom;
        private List<String> matieres;
        private String anneeScolaire;
        private String dateCreation;
    }

    @Data
    public static class SeanceLigne {
        private Long seanceId;
        private String date;
        private String heureDebut;
        private String heureFin;
        private String matiere;
        private String classeNom;
        private String statut;
        private String anneeScolaire;
    }
}
