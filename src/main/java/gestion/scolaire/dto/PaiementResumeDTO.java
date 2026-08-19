package gestion.scolaire.dto;

import lombok.Data;

@Data
public class PaiementResumeDTO {

    private double totalBrut;           // fraisInscription + fraisScolarite
    private double reduction;           // inscription.montantReduction
    private double totalNet;            // brut - reduction
    private double totalPaye;           // somme paiements
    private double resteAPayer;         // totalNet - totalPaye (année courante)
    private double arriereAnterieur;    // impayés cumulés des années précédentes
    private double totalGlobalDu;       // resteAPayer + arriereAnterieur

    private String statutPaiement;      // COMPLET / PARTIEL / IMPAYE
}