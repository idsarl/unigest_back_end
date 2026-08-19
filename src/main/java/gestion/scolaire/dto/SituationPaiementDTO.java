package gestion.scolaire.dto;

import lombok.Data;

@Data
public class SituationPaiementDTO {
    private Long inscriptionId;
    private Long etudiantId;
    private String nom;
    private String prenom;
    private String matricule;
    private String classe;
    private String anneeScolaire;

    private double totalBrut;
    private double reduction;
    private double totalNet;
    private double totalPaye;
    private double resteAPayer;        // dette année courante
    private double arriereAnterieur;   // impayés années précédentes
    private double totalGlobalDu;      // resteAPayer + arriereAnterieur

    private String statutPaiement;     // COMPLET / PARTIEL / IMPAYE
}
