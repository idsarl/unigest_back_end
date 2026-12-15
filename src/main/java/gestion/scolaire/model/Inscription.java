package gestion.scolaire.model;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;


import lombok.Data;

@Data
@Entity
public class Inscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Etudiant etudiant;

    @ManyToOne(optional = false)
    private Classe classe;

    @ManyToOne(optional = false)
    private AnneeScolaire anneeScolaire;

    private LocalDate dateInscription;

    private double montantReduction;

    private String motifReduction;

    private String statut; // INSCRIT, ABANDONNE, TERMINE

    private String motifDepart;

    private LocalDate dateDepart;

    // Snapshot des frais au moment de l'inscription (immunisé contre les changements futurs de Filiere)
    private double fraisInscription;
    private double fraisScolarite;

    @OneToMany(mappedBy = "inscription")
    @JsonIgnore
    private List<Paiement> paiements;
}
