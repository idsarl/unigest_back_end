package gestion.scolaire.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import gestion.scolaire.dto.JourSemaine;
import gestion.scolaire.dto.Periodicite;
import gestion.scolaire.dto.TypeEmploi;
import gestion.scolaire.model.*;
import gestion.scolaire.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Génère un gros volume de données de test réalistes (classes, enseignants, étudiants,
 * notes, présences, paiements...) pour les tests de charge / pagination / dashboards.
 *
 * Désactivé par défaut. Pour l'exécuter une fois (hors profil "prod") :
 *   mvn spring-boot:run -Dspring-boot.run.arguments=--app.seed-bulk.enabled=true
 * ou ajouter temporairement `app.seed-bulk.enabled=true` dans application.properties,
 * puis le retirer après le premier démarrage pour ne pas régénérer les données à chaque redémarrage.
 *
 * Double sécurité : bloqué par le profil Spring "prod" en plus de la propriété, pour qu'une
 * propriété activée par erreur dans une config partagée ne puisse jamais injecter ces données
 * dans une vraie base de production.
 *
 * Toutes les entités créées sont préfixées "BULK-" pour rester facilement identifiables
 * et permettre un nettoyage manuel ultérieur si besoin.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!prod")
@ConditionalOnProperty(prefix = "app.seed-bulk", name = "enabled", havingValue = "true")
public class BulkTestDataSeeder implements CommandLineRunner {

    // ── Volumétrie (ajustable) ──────────────────────────────────────────────
    private static final int NB_NIVEAUX = 3;
    private static final int FILIERES_PAR_NIVEAU = 2;
    private static final int CLASSES_PAR_FILIERE = 3;
    private static final int MATIERES_PAR_CLASSE = 6;
    private static final int AFFECTATIONS_PAR_CLASSE = 3; // doit diviser MATIERES_PAR_CLASSE
    private static final int ENSEIGNANTS_TOTAL = 30;
    private static final int ETUDIANTS_PAR_CLASSE = 30;
    private static final int SEANCES_PAR_AFFECTATION = 4; // 2 passées + aujourd'hui + future
    private static final int MESSAGES_TOTAL = 300;
    private static final int DEPENSES_TOTAL = 40;

    private final NiveauRepository niveauRepository;
    private final FiliereRepository filiereRepository;
    private final ClasseRepository classeRepository;
    private final MatiereRepository matiereRepository;
    private final ClasseMatiereRepository classeMatiereRepository;
    private final EnseignantRepository enseignantRepository;
    private final ParentRepository parentRepository;
    private final EtudiantRepository etudiantRepository;
    private final AnneeScolaireRepository anneeScolaireRepository;
    private final InscriptionRepository inscriptionRepository;
    private final AffectationRepository affectationRepository;
    private final EmploiDuTempsRepository emploiDuTempsRepository;
    private final SeanceRepository seanceRepository;
    private final AppelRepository appelRepository;
    private final NoteRepository noteRepository;
    private final PaiementRepository paiementRepository;
    private final MessageRepository messageRepository;
    private final CategorieDepenseRepository categorieDepenseRepository;
    private final DepenseRepository depenseRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String[] PRENOMS_M = {
            "Mamadou", "Ibrahima", "Ousmane", "Moussa", "Aliou", "Cheikh", "Abdoulaye", "Modou",
            "Serigne", "Babacar", "Amadou", "Souleymane", "Mouhamed", "Alassane", "Yaya",
            "Boubacar", "Lamine", "Assane", "Pape", "Thierno"
    };
    private static final String[] PRENOMS_F = {
            "Fatou", "Aissatou", "Mariama", "Awa", "Aminata", "Khady", "Ndeye", "Bineta",
            "Coumba", "Astou", "Rama", "Sokhna", "Adama", "Marieme", "Dieynaba",
            "Oumou", "Fatoumata", "Aida", "Ramatoulaye", "Fama"
    };
    private static final String[] NOMS = {
            "Diallo", "Ndiaye", "Sarr", "Ba", "Fall", "Gueye", "Diop", "Sy", "Niang", "Faye",
            "Sow", "Cisse", "Kane", "Toure", "Diagne", "Mbaye", "Thiam", "Sane", "Camara",
            "Kanoute", "Diatta", "Gning", "Seck", "Wade", "Sagna", "Diouf", "Gomis", "Coly", "Badji", "Manga"
    };
    private static final String[] MATIERES_POOL = {
            "Mathématiques", "Français", "Anglais", "Physique-Chimie", "SVT", "Histoire-Géographie",
            "Philosophie", "Économie", "Informatique", "EPS", "Arts Plastiques", "Musique",
            "Technologie", "SES", "Espagnol", "Algèbre"
    };
    private static final JourSemaine[] JOURS_ROTATION = {
            JourSemaine.LUNDI, JourSemaine.MARDI, JourSemaine.MERCREDI, JourSemaine.JEUDI, JourSemaine.VENDREDI
    };
    private static final ModePaiement[] MODES_PAIEMENT = ModePaiement.values();

    @Override
    @Transactional
    public void run(String... args) {
        long dejaPresent = niveauRepository.findAll().stream()
                .filter(n -> n.getNom() != null && n.getNom().startsWith("BULK-"))
                .count();
        if (dejaPresent > 0) {
            log.warn("BulkTestDataSeeder: des données BULK- existent déjà ({} niveau(x)). " +
                    "Seeding ignoré pour éviter les doublons. Retirez app.seed-bulk.enabled si besoin.", dejaPresent);
            return;
        }

        AnneeScolaire annee = anneeScolaireRepository.findByActiveTrue().orElse(null);
        if (annee == null) {
            log.error("BulkTestDataSeeder: aucune année scolaire active trouvée. " +
                    "Créez/activez une année scolaire avant de lancer la génération de données de test.");
            return;
        }

        log.info("=== BulkTestDataSeeder: début de la génération de données de test ===");
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int[] compteur = {0}; // compteur global pour garantir des emails/telephones uniques

        // 1) Niveaux / Filières / Classes ------------------------------------------------
        List<Classe> classes = new ArrayList<>();
        for (int n = 1; n <= NB_NIVEAUX; n++) {
            Niveau niveau = niveauRepository.save(new Niveau(null, "BULK-Niveau " + n));
            for (int f = 1; f <= FILIERES_PAR_NIVEAU; f++) {
                Filiere filiere = new Filiere();
                filiere.setNom("BULK-Filiere " + n + "-" + f);
                filiere.setActif(true);
                filiere.setFraisInscription(25000 + rnd.nextInt(6) * 5000);
                filiere.setFraisScolarite(200000 + rnd.nextInt(10) * 25000);
                filiere.setNiveau(niveau);
                filiere = filiereRepository.save(filiere);

                for (int c = 1; c <= CLASSES_PAR_FILIERE; c++) {
                    Classe classe = new Classe();
                    classe.setNom("BULK-N" + n + "F" + f + "-C" + c);
                    classe.setFiliere(filiere);
                    classes.add(classeRepository.save(classe));
                }
            }
        }
        log.info("{} classes créées.", classes.size());

        // 2) Matières (réutilisées si déjà seedées) + ClasseMatiere ------------------------
        List<Matiere> matieres = new ArrayList<>();
        for (String nom : MATIERES_POOL) {
            Matiere matiere = matiereRepository.findByNomContainingIgnoreCase(nom).stream()
                    .filter(m -> m.getNom().equalsIgnoreCase(nom))
                    .findFirst()
                    .orElseGet(() -> {
                        Matiere m = new Matiere();
                        m.setNom(nom);
                        m.setStatut(true);
                        return matiereRepository.save(m);
                    });
            matieres.add(matiere);
        }

        // matieres assignées à chaque classe (sous-liste stable de MATIERES_PAR_CLASSE matières)
        Map<Long, List<Matiere>> matieresParClasse = new HashMap<>();
        for (int i = 0; i < classes.size(); i++) {
            Classe classe = classes.get(i);
            List<Matiere> subset = new ArrayList<>();
            for (int k = 0; k < MATIERES_PAR_CLASSE; k++) {
                Matiere m = matieres.get((i + k) % matieres.size());
                subset.add(m);
                if (!classeMatiereRepository.existsByClasseIdAndMatiereId(classe.getId(), m.getId())) {
                    ClasseMatiere cm = new ClasseMatiere();
                    cm.setClasse(classe);
                    cm.setMatiere(m);
                    cm.setCoefficient(1 + rnd.nextInt(4));
                    classeMatiereRepository.save(cm);
                }
            }
            matieresParClasse.put(classe.getId(), subset);
        }
        log.info("Matières attachées à chaque classe.");

        // 3) Enseignants --------------------------------------------------------------------
        List<Enseignant> enseignants = new ArrayList<>();
        String encodedPassword = passwordEncoder.encode("123456");
        for (int i = 0; i < ENSEIGNANTS_TOTAL; i++) {
            Enseignant prof = new Enseignant();
            remplirIdentite(prof, rnd, compteur, "prof");
            prof.setPassword(encodedPassword);
            prof.setRole(Role.ENSEIGNANT);
            prof.setActif(true);
            prof.setSpecialite(matieres.get(rnd.nextInt(matieres.size())).getNom());
            prof.setAdresse("Quartier " + (1 + rnd.nextInt(20)) + ", Bamako");
            enseignants.add(enseignantRepository.save(prof));
        }
        log.info("{} enseignants créés.", enseignants.size());

        // 4) Affectations + Emploi du temps --------------------------------------------------
        Map<Long, Map<Long, Affectation>> affectationParClasseEtMatiere = new HashMap<>();
        List<Affectation> affectations = new ArrayList<>();
        int matieresParAffectation = MATIERES_PAR_CLASSE / AFFECTATIONS_PAR_CLASSE;
        for (Classe classe : classes) {
            List<Matiere> subset = matieresParClasse.get(classe.getId());
            Map<Long, Affectation> parMatiere = new HashMap<>();
            for (int a = 0; a < AFFECTATIONS_PAR_CLASSE; a++) {
                Enseignant prof = enseignants.get(rnd.nextInt(enseignants.size()));
                List<Matiere> matieresAffectation = subset.subList(
                        a * matieresParAffectation,
                        Math.min((a + 1) * matieresParAffectation, subset.size()));

                Affectation affectation = new Affectation();
                affectation.setEnseignant(prof);
                affectation.setClasse(classe);
                affectation.setAnneeScolaire(annee);
                affectation.setMatieres(new ArrayList<>(matieresAffectation));
                affectation.setDateCreation(LocalDate.now().minusMonths(3));
                affectation = affectationRepository.save(affectation);
                affectations.add(affectation);
                for (Matiere m : matieresAffectation) {
                    parMatiere.put(m.getId(), affectation);
                }

                // Emploi du temps : un créneau hebdomadaire matin, jour distinct par affectation de la classe
                EmploiDuTemps edt = new EmploiDuTemps();
                edt.setClasse(classe);
                edt.setEnseignant(prof);
                edt.setMatiere(matieresAffectation.get(0));
                edt.setJours(new HashSet<>(List.of(JOURS_ROTATION[a % JOURS_ROTATION.length])));
                edt.setHeureDebut(LocalTime.of(8, 0));
                edt.setHeureFin(LocalTime.of(10, 0));
                edt.setDateDebut(annee.getDateDebut());
                edt.setDateFin(annee.getDateFin());
                edt.setCouleur("blue");
                edt.setType(TypeEmploi.COURS);
                edt.setActif(true);
                edt.setPeriodicite(Periodicite.HEBDOMADAIRE);
                edt.setDescription("Cours de " + matieresAffectation.get(0).getNom());
                edt.setAnneeScolaire(annee);
                emploiDuTempsRepository.save(edt);

                // Séances : 2 passées (terminées), aujourd'hui, future (planifiées)
                JourSemaine jour = JOURS_ROTATION[a % JOURS_ROTATION.length];
                for (int s = 0; s < SEANCES_PAR_AFFECTATION; s++) {
                    Seance seance = new Seance();
                    seance.setAffectation(affectation);
                    seance.setAnneeScolaire(annee);
                    seance.setMatiere(matieresAffectation.get(0).getNom());
                    seance.setHeureDebut(LocalTime.of(8, 0));
                    seance.setHeureFin(LocalTime.of(10, 0));
                    seance.setDateCreation(LocalDateTime.now());
                    if (s < 2) {
                        seance.setDate(LocalDate.now().minusWeeks(2L * (2 - s)));
                        seance.setStatut(StatutSeance.TERMINEE);
                    } else if (s == 2) {
                        seance.setDate(LocalDate.now());
                        seance.setStatut(StatutSeance.PLANIFIEE);
                    } else {
                        seance.setDate(LocalDate.now().plusWeeks(1));
                        seance.setStatut(StatutSeance.PLANIFIEE);
                    }
                    seance = seanceRepository.save(seance);

                    // Appels pour les séances terminées
                    if (seance.getStatut() == StatutSeance.TERMINEE) {
                        // rempli plus bas une fois les étudiants de la classe connus
                        seancesTermineesParClasse.computeIfAbsent(classe.getId(), k -> new ArrayList<>()).add(seance);
                    }
                }
            }
            affectationParClasseEtMatiere.put(classe.getId(), parMatiere);
        }
        log.info("{} affectations, emplois du temps et séances créés.", affectations.size());

        // 5) Parents + Étudiants + Inscriptions + Notes + Appels + Paiements -----------------
        int totalEtudiants = 0;
        int totalNotes = 0;
        int totalAppels = 0;
        int totalPaiements = 0;
        for (Classe classe : classes) {
            Filiere filiere = classe.getFiliere();
            List<Matiere> subset = matieresParClasse.get(classe.getId());
            Map<Long, Affectation> parMatiere = affectationParClasseEtMatiere.get(classe.getId());
            List<Seance> seancesTerminees = seancesTermineesParClasse.getOrDefault(classe.getId(), List.of());
            List<Etudiant> etudiantsClasse = new ArrayList<>();

            for (int e = 0; e < ETUDIANTS_PAR_CLASSE; e++) {
                Parent parent;
                if (e % 2 == 0) {
                    Parent p = new Parent();
                    remplirIdentite(p, rnd, compteur, "parent");
                    p.setPassword(encodedPassword);
                    p.setRole(Role.PARENT);
                    p.setActif(true);
                    p.setAdresse("Quartier " + (1 + rnd.nextInt(20)) + ", Bamako");
                    parent = parentRepository.save(p);
                    dernierParent = parent;
                } else {
                    parent = dernierParent;
                }

                Etudiant etudiant = new Etudiant();
                remplirIdentite(etudiant, rnd, compteur, "etu");
                etudiant.setPassword(encodedPassword);
                etudiant.setRole(Role.ETUDIANT);
                etudiant.setActif(true);
                etudiant.setMatricule("BULK-ETU-" + LocalDate.now().getYear() + "-" + String.format("%05d", ++matriculeSeq));
                etudiant.setDateNaissance(LocalDate.now().minusYears(15 + rnd.nextInt(10)).minusDays(rnd.nextInt(365)));
                etudiant.setParent(parent);
                etudiant = etudiantRepository.save(etudiant);
                etudiantsClasse.add(etudiant);
                totalEtudiants++;

                double reduction = rnd.nextInt(10) == 0 ? 10000 : 0;
                Inscription inscription = new Inscription();
                inscription.setEtudiant(etudiant);
                inscription.setClasse(classe);
                inscription.setAnneeScolaire(annee);
                inscription.setDateInscription(LocalDate.now().minusMonths(3).plusDays(rnd.nextInt(20)));
                inscription.setMontantReduction(reduction);
                inscription.setMotifReduction(reduction > 0 ? "Bourse d'excellence" : "");
                inscription.setStatut("INSCRIT");
                inscription = inscriptionRepository.save(inscription);

                // Paiement(s)
                double totalDu = filiere.getFraisInscription() + filiere.getFraisScolarite() - reduction;
                int nbPaiements = 1 + rnd.nextInt(2);
                for (int p = 0; p < nbPaiements; p++) {
                    Paiement paiement = new Paiement();
                    paiement.setInscription(inscription);
                    paiement.setMontant(Math.max(5000, Math.round(totalDu / nbPaiements)));
                    paiement.setDatePaiement(LocalDate.now().minusMonths(2).plusDays(rnd.nextInt(60)));
                    paiement.setModePaiement(MODES_PAIEMENT[rnd.nextInt(MODES_PAIEMENT.length)]);
                    paiement.setReference("BULK-PAI-" + (++paiementSeq));
                    paiementRepository.save(paiement);
                    totalPaiements++;
                }

                // Notes : 2 périodes x (DEVOIR + COMPOSITION) par matière de la classe
                for (Matiere matiere : subset) {
                    Affectation affectation = parMatiere.get(matiere.getId());
                    if (affectation == null) continue;
                    double coefficient = classeMatiereRepository
                            .findByClasseIdAndMatiereId(classe.getId(), matiere.getId())
                            .map(ClasseMatiere::getCoefficient).orElse(1.0);
                    for (int periode = 1; periode <= 2; periode++) {
                        for (TypeNote type : new TypeNote[]{TypeNote.DEVOIR, TypeNote.COMPOSITION}) {
                            Note note = new Note();
                            note.setEtudiant(etudiant);
                            note.setAffectation(affectation);
                            note.setAnneeScolaire(annee);
                            note.setMatiere(matiere);
                            note.setValeur(Math.round((5 + rnd.nextDouble() * 15) * 2) / 2.0);
                            note.setCoefficient(coefficient);
                            note.setType(type);
                            note.setPeriode(periode);
                            note.setTypePeriode(TypePeriode.TRIMESTRE);
                            note.setDateEvaluation(LocalDate.now().minusMonths(3 - periode).plusDays(rnd.nextInt(20)));
                            noteRepository.save(note);
                            totalNotes++;
                        }
                    }
                }
            }

            // Appels pour les séances terminées de cette classe
            for (Seance seance : seancesTerminees) {
                for (Etudiant etudiant : etudiantsClasse) {
                    Appel appel = new Appel();
                    appel.setSeance(seance);
                    appel.setEtudiant(etudiant);
                    int tirage = rnd.nextInt(20);
                    if (tirage == 0) {
                        appel.setStatut(StatutPresence.ABSENT);
                        appel.setMotif("Non justifié");
                    } else if (tirage == 1) {
                        appel.setStatut(StatutPresence.RETARD);
                        appel.setMinutesRetard(5 + rnd.nextInt(20));
                    } else {
                        appel.setStatut(StatutPresence.PRESENT);
                    }
                    appelRepository.save(appel);
                    totalAppels++;
                }
            }
            log.info("Classe {} : {} étudiants générés.", classe.getNom(), etudiantsClasse.size());
        }
        log.info("{} étudiants, {} notes, {} appels, {} paiements créés.",
                totalEtudiants, totalNotes, totalAppels, totalPaiements);

        // 6) Messages entre enseignants et parents ------------------------------------------
        for (int i = 0; i < MESSAGES_TOTAL; i++) {
            Utilisateur expediteur = enseignants.get(rnd.nextInt(enseignants.size()));
            Etudiant unEtudiant = etudiantRepository.findByMatricule(
                    "BULK-ETU-" + LocalDate.now().getYear() + "-" + String.format("%05d", 1 + rnd.nextInt(matriculeSeq)))
                    .orElse(null);
            if (unEtudiant == null || unEtudiant.getParent() == null) continue;
            Message message = new Message();
            message.setExpediteur(expediteur);
            message.setDestinataire(unEtudiant.getParent());
            message.setContenu("Message de test #" + i + " concernant " + unEtudiant.getPrenom());
            message.setDateEnvoi(LocalDateTime.now().minusDays(rnd.nextInt(60)));
            message.setLu(rnd.nextBoolean());
            messageRepository.save(message);
        }
        log.info("Messages de test créés.");

        // 7) Dépenses -------------------------------------------------------------------------
        CategorieDepense categorie = categorieDepenseRepository.findByNom("BULK-Fournitures")
                .orElseGet(() -> {
                    CategorieDepense c = new CategorieDepense();
                    c.setNom("BULK-Fournitures");
                    c.setDescription("Catégorie de test générée automatiquement");
                    return categorieDepenseRepository.save(c);
                });
        for (int i = 0; i < DEPENSES_TOTAL; i++) {
            Depense depense = new Depense();
            depense.setLibelle("Dépense de test #" + i);
            depense.setMontant(5000.0 + rnd.nextInt(20) * 2500);
            depense.setDateDepense(LocalDate.now().minusDays(rnd.nextInt(90)));
            depense.setDescription("Générée par BulkTestDataSeeder");
            depense.setModePaiement("ESPECES");
            depense.setDateCreation(LocalDate.now());
            depense.setCategorieDepense(categorie);
            depense.setAnneeScolaire(annee);
            depenseRepository.save(depense);
        }
        log.info("{} dépenses créées.", DEPENSES_TOTAL);

        log.info("=== BulkTestDataSeeder: génération terminée avec succès ===");
    }

    // état partagé entre les phases (méthode run() unique, pas besoin de thread-safety)
    private final Map<Long, List<Seance>> seancesTermineesParClasse = new HashMap<>();
    private Parent dernierParent;
    private int matriculeSeq = 0;
    private int paiementSeq = 0;

    private void remplirIdentite(Utilisateur u, ThreadLocalRandom rnd, int[] compteur, String prefixeEmail) {
        boolean masculin = rnd.nextBoolean();
        String prenom = masculin
                ? PRENOMS_M[rnd.nextInt(PRENOMS_M.length)]
                : PRENOMS_F[rnd.nextInt(PRENOMS_F.length)];
        String nom = NOMS[rnd.nextInt(NOMS.length)];
        int index = ++compteur[0];
        u.setPrenom(prenom);
        u.setNom(nom);
        u.setEmail(prefixeEmail + index + "." + prenom.toLowerCase() + "." + nom.toLowerCase() + "@bulktest.local");
        u.setTelephone("70" + String.format("%07d", index));
    }
}
