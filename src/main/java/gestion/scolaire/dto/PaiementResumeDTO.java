package gestion.scolaire.dto;

import java.util.List;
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

    // Liste des paiements effectués (pour l'affichage du reçu)
    private List<PaiementLigneDTO> paiements;

    @Data
    public static class PaiementLigneDTO {
        private Long id;
        private double montant;
        private String datePaiement;
        private String modePaiement;
        private String reference;
    }
}