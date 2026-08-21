package gestion.scolaire.dto;

import lombok.Data;

import java.util.List;

@Data
public class ParentProfilDTO {

    private List<EnfantDTO> enfants;

    @Data
    public static class EnfantDTO {
        private Long etudiantId;
        private String nom;
        private String prenom;
        private String matricule;
        private String classeNom;
        private String filiereNom;
        private String niveauNom;
        private String statutInscription;
        private String anneeScolaire;

        // Financier
        private double fraisTotal;
        private double totalPaye;
        private double resteAPayer;
        private String statutPaiement;

        // Notes
        private List<NoteLigneDTO> notes;
    }

    @Data
    public static class NoteLigneDTO {
        private Long noteId;
        private String matiere;
        private double valeur;
        private double coefficient;
        private String typeNote;
        private String typePeriode;
        private int periode;
        private String dateEvaluation;
    }
}
