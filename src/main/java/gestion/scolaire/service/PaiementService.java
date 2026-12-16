package gestion.scolaire.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import gestion.scolaire.dto.PaiementResumeDTO;
import gestion.scolaire.dto.SituationPaiementDTO;
import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.Inscription;
import gestion.scolaire.model.ModePaiement;
import gestion.scolaire.model.Paiement;
import gestion.scolaire.repository.InscriptionRepository;
import gestion.scolaire.repository.PaiementRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final InscriptionRepository inscriptionRepository;
    private final AnneeScolaireService anneeScolaireService;

    // ─────────────────────────────────────────────────────────────────────────
    // Écriture
    // ─────────────────────────────────────────────────────────────────────────

    public Paiement effectuerPaiement(Long inscriptionId, double montant, ModePaiement mode) {
        if (montant <= 0) {
            throw new RuntimeException("Le montant du paiement doit être supérieur à zéro");
        }

        Inscription inscription = inscriptionRepository.findById(inscriptionId)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable"));

        Paiement paiement = new Paiement();
        paiement.setInscription(inscription);
        paiement.setMontant(montant);
        paiement.setDatePaiement(LocalDate.now());
        paiement.setModePaiement(mode);
        paiement.setReference(genererRef());

        return paiementRepository.save(paiement);
    }

    public Paiement modifierPaiement(Long paiementId, Long inscriptionId, double montant, ModePaiement mode) {
        Paiement paiement = paiementRepository.findById(paiementId)
                .orElseThrow(() -> new RuntimeException("Paiement introuvable"));

        paiement.setMontant(montant);
        paiement.setModePaiement(mode);
        if (inscriptionId != null) {
            Inscription inscription = inscriptionRepository.findById(inscriptionId)
                    .orElseThrow(() -> new RuntimeException("Inscription introuvable"));
            paiement.setInscription(inscription);
        }

        return paiementRepository.save(paiement);
    }

    public void supprimerPaiement(Long paiementId) {
        paiementRepository.deleteById(paiementId);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lecture — filtrées par année scolaire active
    // ─────────────────────────────────────────────────────────────────────────

    /** Tous les paiements de l'année scolaire active. */
    public List<Paiement> getAllPaiements() {
        return paiementRepository.findByAnneeId(anneeActiveId());
    }

    /** Paiements d'un étudiant pour l'année scolaire active. */
    public List<Paiement> getPaiementsParEtudiant(Long etudiantId) {
        return paiementRepository.findByEtudiantIdAndAnneeId(etudiantId, anneeActiveId());
    }

    /** Historique des paiements d'un étudiant dans une classe et année spécifiques. */
    public List<Paiement> getHistoriquePaiementsEtudiant(Long etudiantId, Long classeId, Long anneeId) {
        return paiementRepository.findByEtudiantClasseAnnee(etudiantId, classeId, anneeId);
    }

    /** Historique des paiements par classe et année scolaire (pour rapports). */
    public List<Paiement> getHistoriquePaiements(Long classeId, Long anneeId) {
        return paiementRepository.findByClasseAndAnnee(classeId, anneeId);
    }

    public Paiement getPaiementById(Long paiementId) {
        return paiementRepository.findById(paiementId)
                .orElseThrow(() -> new RuntimeException("Paiement introuvable"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Calculs
    // ─────────────────────────────────────────────────────────────────────────

    public double calculerTotalPaye(Long inscriptionId) {
        Inscription inscription = inscriptionRepository.findById(inscriptionId)
                .orElseThrow(() -> new RuntimeException("Inscription introuvable"));
        Double total = paiementRepository.sumMontantByInscription(inscription);
        return total == null ? 0 : total;
    }

    /** Résumé complet incluant les arriérés des années précédentes. */
    public PaiementResumeDTO calculerResume(Inscription inscription) {
        return calculerResumeInterne(inscription, true);
    }

    /** Calcul interne, sans récursion sur les arriérés si includeArrieres=false. */
    private PaiementResumeDTO calculerResumeInterne(Inscription inscription, boolean includeArrieres) {
        // Utilise le snapshot des frais stockés dans l'inscription pour ne pas être affecté
        // par les modifications ultérieures des frais de la filière
        double fraisInscription = inscription.getFraisInscription() > 0
                ? inscription.getFraisInscription()
                : inscription.getClasse().getFiliere().getFraisInscription();
        double fraisScolarite = inscription.getFraisScolarite() > 0
                ? inscription.getFraisScolarite()
                : inscription.getClasse().getFiliere().getFraisScolarite();
        double totalBrut        = fraisInscription + fraisScolarite;
        double reduction        = inscription.getMontantReduction();
        double totalNet         = totalBrut - reduction;
        double totalPaye        = inscription.getPaiements()
                .stream()
                .mapToDouble(Paiement::getMontant)
                .sum();
        double reste = totalNet - totalPaye;

        List<PaiementResumeDTO.PaiementLigneDTO> lignes = inscription.getPaiements().stream()
                .map(p -> {
                    PaiementResumeDTO.PaiementLigneDTO l = new PaiementResumeDTO.PaiementLigneDTO();
                    l.setId(p.getId());
                    l.setMontant(p.getMontant());
                    l.setDatePaiement(p.getDatePaiement() != null ? p.getDatePaiement().toString() : "");
                    l.setModePaiement(p.getModePaiement() != null ? p.getModePaiement().name() : "");
                    l.setReference(p.getReference());
                    return l;
                })
                .collect(Collectors.toList());

        PaiementResumeDTO dto = new PaiementResumeDTO();
        dto.setTotalBrut(totalBrut);
        dto.setReduction(reduction);
        dto.setTotalNet(totalNet);
        dto.setTotalPaye(totalPaye);
        dto.setResteAPayer(Math.max(reste, 0));
        dto.setPaiements(includeArrieres ? lignes : new ArrayList<>());

        if (reste <= 0) {
            dto.setStatutPaiement("COMPLET");
        } else if (totalPaye > 0) {
            dto.setStatutPaiement("PARTIEL");
        } else {
            dto.setStatutPaiement("IMPAYE");
        }

        if (includeArrieres) {
            double arrieres = calculerArrieres(
                    inscription.getEtudiant().getId(),
                    inscription.getAnneeScolaire());

            // L'excédent de paiement de l'année en cours vient en déduction des arriérés
            double excedent = Math.max(0, totalPaye - totalNet);
            double arriereAjuste = Math.max(0, arrieres - excedent);
            double globalDu = Math.max(reste, 0) + arriereAjuste;

            dto.setArriereAnterieur(arriereAjuste);
            dto.setTotalGlobalDu(globalDu);

            // Recalculer le statut sur la base du global (arriérés inclus)
            if (globalDu <= 0) {
                dto.setStatutPaiement("COMPLET");
            } else if (totalPaye > 0) {
                dto.setStatutPaiement("PARTIEL");
            } else {
                dto.setStatutPaiement("IMPAYE");
            }
        } else {
            dto.setArriereAnterieur(0);
            dto.setTotalGlobalDu(Math.max(reste, 0));
        }

        return dto;
    }

    /**
     * Somme des impayés des années ANTÉRIEURES à l'année donnée pour un étudiant.
     * Les inscriptions des années suivantes (ex. réinscription déjà faite pour la rentrée)
     * ne sont pas comptées.
     */
    public double calculerArrieres(Long etudiantId, AnneeScolaire annee) {
        List<Inscription> anciennes = inscriptionRepository
                .findByEtudiantIdAndAnneeScolaireIdNot(etudiantId, annee.getId());
        double total = 0;
        for (Inscription insc : anciennes) {
            if (!estAnterieure(insc.getAnneeScolaire(), annee)) {
                continue;
            }
            PaiementResumeDTO r = calculerResumeInterne(insc, false);
            if (r.getResteAPayer() > 0) {
                total += r.getResteAPayer();
            }
        }
        return total;
    }

    /**
     * Vrai si l'année {@code a} précède l'année {@code reference}.
     * Comparaison sur la date de début ; à défaut (date manquante), sur l'ordre de création (id).
     */
    private boolean estAnterieure(AnneeScolaire a, AnneeScolaire reference) {
        if (a == null || reference == null) {
            return false;
        }
        if (a.getDateDebut() != null && reference.getDateDebut() != null) {
            return a.getDateDebut().isBefore(reference.getDateDebut());
        }
        return a.getId() != null && reference.getId() != null && a.getId() < reference.getId();
    }

    /** Situation financière de tous les étudiants d'une classe pour une année donnée. */
    public List<SituationPaiementDTO> getSituationPaiements(Long classeId, Long anneeId) {
        List<Inscription> inscriptions = inscriptionRepository
                .findByClasseIdAndAnneeScolaireId(classeId, anneeId);

        List<SituationPaiementDTO> result = new ArrayList<>();
        for (Inscription insc : inscriptions) {
            PaiementResumeDTO resume = calculerResume(insc);

            SituationPaiementDTO dto = new SituationPaiementDTO();
            dto.setInscriptionId(insc.getId());
            dto.setEtudiantId(insc.getEtudiant().getId());
            dto.setNom(insc.getEtudiant().getNom());
            dto.setPrenom(insc.getEtudiant().getPrenom());
            dto.setMatricule(insc.getEtudiant().getMatricule());
            dto.setClasse(insc.getClasse().getNom());
            dto.setAnneeScolaire(insc.getAnneeScolaire().getLibelle());
            dto.setTotalBrut(resume.getTotalBrut());
            dto.setReduction(resume.getReduction());
            dto.setTotalNet(resume.getTotalNet());
            dto.setTotalPaye(resume.getTotalPaye());
            dto.setResteAPayer(resume.getResteAPayer());
            dto.setArriereAnterieur(resume.getArriereAnterieur());
            dto.setTotalGlobalDu(resume.getTotalGlobalDu());
            dto.setStatutPaiement(resume.getStatutPaiement());
            result.add(dto);
        }
        return result;
    }

    // ─────────────────────────────────────────────────────────────────────────

    private String genererRef() {
        int annee  = LocalDate.now().getYear();
        long count = paiementRepository.count();
        return "PAI-" + annee + "-" + String.format("%04d", count + 1);
    }

    private Long anneeActiveId() {
        return anneeScolaireService.getAnneeCourante().getId();
    }
}
