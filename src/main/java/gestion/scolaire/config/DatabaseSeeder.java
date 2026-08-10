package gestion.scolaire.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import gestion.scolaire.model.*;
import gestion.scolaire.dto.*;
import gestion.scolaire.repository.*;
import gestion.scolaire.service.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Jeu de données de démonstration, réservé aux environnements de développement.
 * Désactivé en production via le profil Spring ("prod") pour éviter de créer
 * des comptes avec des identifiants prévisibles (admin@unigest.com, etc.) sur une vraie base.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!prod")
public class DatabaseSeeder implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final AdminRepository adminRepository;
    private final EnseignantRepository enseignantRepository;
    private final ParentRepository parentRepository;
    private final EtudiantRepository etudiantRepository;
    private final EtudiantService etudiantService;
    private final AnneeScolaireRepository anneeScolaireRepository;
    private final NiveauRepository niveauRepository;
    private final FiliereRepository filiereRepository;
    private final ClasseRepository classeRepository;
    private final MatiereRepository matiereRepository;
    private final ClasseMatiereRepository classeMatiereRepository;
    private final InscriptionRepository inscriptionRepository;
    private final AffectationRepository affectationRepository;
    private final EmploiDuTempsRepository emploiDuTempsRepository;
    private final SeanceRepository seanceRepository;
    private final AppelRepository appelRepository;
    private final NoteRepository noteRepository;
    private final PaiementRepository paiementRepository;
    private final MessageRepository messageRepository;
    private final BulletinRepository bulletinRepository;
    private final CategorieDepenseRepository categorieDepenseRepository;
    private final DepenseRepository depenseRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (utilisateurRepository.count() > 0) {
            log.info("La base de données contient déjà des données. Seeding annulé.");
            return;
        }

        log.info("Début du seeding de la base de données...");

        String encodedPassword = passwordEncoder.encode("123456");

        // 1. Année Scolaire
        AnneeScolaire annee = new AnneeScolaire();
        annee.setLibelle("2025-2026");
        annee.setDateDebut(LocalDate.of(2025, 9, 1));
        annee.setDateFin(LocalDate.of(2026, 8, 31));
        annee.setDateAjout(LocalDate.now());
        annee.setActive(true);
        annee = anneeScolaireRepository.save(annee);

        // === JEU DE DONNÉES 1 ===
        {
            // 2. Niveaux
            Niveau n1 = niveauRepository.save(new Niveau(null, "Licence 1"));
            Niveau n2 = niveauRepository.save(new Niveau(null, "Licence 2"));
            Niveau n3 = niveauRepository.save(new Niveau(null, "Licence 3"));

            // 3. Filières
            Filiere filiere = new Filiere();
            filiere.setNom("Génie Logiciel");
            filiere.setActif(true);
            filiere.setFraisInscription(50000);
            filiere.setFraisScolarite(500000);
            filiere.setNiveau(n3);
            filiere = filiereRepository.save(filiere);

            // 4. Classes
            Classe classe = new Classe();
            classe.setNom("L3-GL");
            classe.setFiliere(filiere);
            classe = classeRepository.save(classe);

            // 5. Matières
            Matiere mat1 = new Matiere();
            mat1.setNom("Algèbre");
            mat1.setStatut(true);
            mat1 = matiereRepository.save(mat1);

            Matiere mat2 = new Matiere();
            mat2.setNom("Conception Logicielle");
            mat2.setStatut(true);
            mat2 = matiereRepository.save(mat2);

            Matiere mat3 = new Matiere();
            mat3.setNom("Base de données");
            mat3.setStatut(true);
            mat3 = matiereRepository.save(mat3);

            // 6. ClasseMatiere (Coefficients)
            ClasseMatiere cm1 = new ClasseMatiere();
            cm1.setClasse(classe);
            cm1.setMatiere(mat1);
            cm1.setCoefficient(3.0);
            classeMatiereRepository.save(cm1);

            ClasseMatiere cm2 = new ClasseMatiere();
            cm2.setClasse(classe);
            cm2.setMatiere(mat2);
            cm2.setCoefficient(4.0);
            classeMatiereRepository.save(cm2);

            ClasseMatiere cm3 = new ClasseMatiere();
            cm3.setClasse(classe);
            cm3.setMatiere(mat3);
            cm3.setCoefficient(3.0);
            classeMatiereRepository.save(cm3);

            // 7. Utilisateurs
            // Admin
            Admin admin = new Admin();
            admin.setNom("Super");
            admin.setPrenom("Admin");
            admin.setEmail("admin@unigest.com");
            admin.setTelephone("770000001");
            admin.setPassword(encodedPassword);
            admin.setRole(Role.ADMIN);
            admin.setActif(true);
            admin = adminRepository.save(admin);

            // Enseignant
            Enseignant prof = new Enseignant();
            prof.setNom("Diop");
            prof.setPrenom("Abdou");
            prof.setEmail("prof@unigest.com");
            prof.setTelephone("770000002");
            prof.setPassword(encodedPassword);
            prof.setRole(Role.ENSEIGNANT);
            prof.setActif(true);
            prof.setSpecialite("Informatique");
            prof.setAdresse("Dakar Plateau");
            prof = enseignantRepository.save(prof);

            // Parent
            Parent parent = new Parent();
            parent.setNom("Ndiaye");
            parent.setPrenom("Modou");
            parent.setEmail("parent@unigest.com");
            parent.setTelephone("770000003");
            parent.setPassword(encodedPassword);
            parent.setRole(Role.PARENT);
            parent.setActif(true);
            parent.setAdresse("Dakar Fann");
            parent = parentRepository.save(parent);

            // Etudiants
            Etudiant etu1 = new Etudiant();
            etu1.setNom("Sall");
            etu1.setPrenom("Moussa");
            etu1.setEmail("student1@unigest.com");
            etu1.setTelephone("770000004");
            etu1.setPassword(encodedPassword);
            etu1.setRole(Role.ETUDIANT);
            etu1.setActif(true);
            etu1.setMatricule("MAT001");
            etu1.setDateNaissance(LocalDate.of(2002, 5, 10));
            etu1.setParent(parent);
            etu1 = etudiantRepository.save(etu1);

            Etudiant etu2 = new Etudiant();
            etu2.setNom("Gueye");
            etu2.setPrenom("Fatou");
            etu2.setEmail("student2@unigest.com");
            etu2.setTelephone("770000005");
            etu2.setPassword(encodedPassword);
            etu2.setRole(Role.ETUDIANT);
            etu2.setActif(true);
            etu2.setMatricule("MAT002");
            etu2.setDateNaissance(LocalDate.of(2003, 8, 15));
            etu2.setParent(parent);
            etu2 = etudiantRepository.save(etu2);

            // 8. Inscriptions
            Inscription ins1 = new Inscription();
            ins1.setEtudiant(etu1);
            ins1.setClasse(classe);
            ins1.setAnneeScolaire(annee);
            ins1.setDateInscription(LocalDate.now().minusDays(10));
            ins1.setMontantReduction(0.0);
            ins1.setMotifReduction("");
            ins1.setStatut("INSCRIT");
            ins1 = inscriptionRepository.save(ins1);

            Inscription ins2 = new Inscription();
            ins2.setEtudiant(etu2);
            ins2.setClasse(classe);
            ins2.setAnneeScolaire(annee);
            ins2.setDateInscription(LocalDate.now().minusDays(9));
            ins2.setMontantReduction(50000.0);
            ins2.setMotifReduction("Bourse d'excellence");
            ins2.setStatut("INSCRIT");
            ins2 = inscriptionRepository.save(ins2);

            // 9. Affectation (Prof - Classe - Matières)
            Affectation aff = new Affectation();
            aff.setEnseignant(prof);
            aff.setClasse(classe);
            aff.setAnneeScolaire(annee);
            aff.setMatieres(Arrays.asList(mat1, mat2, mat3));
            aff.setDateCreation(LocalDate.now().minusDays(15));
            aff.setDateModification(LocalDate.now().minusDays(15));
            aff = affectationRepository.save(aff);

            // 10. Emploi du Temps
            // Lundi : Algèbre 8h30 - 10h30
            EmploiDuTemps edt1 = new EmploiDuTemps();
            edt1.setClasse(classe);
            edt1.setEnseignant(prof);
            edt1.setMatiere(mat1);
            edt1.setJours(new HashSet<>(Arrays.asList(JourSemaine.LUNDI)));
            edt1.setHeureDebut(LocalTime.of(8, 30));
            edt1.setHeureFin(LocalTime.of(10, 30));
            edt1.setDateDebut(LocalDate.of(2025, 9, 1));
            edt1.setDateFin(LocalDate.of(2026, 8, 31));
            edt1.setCouleur("blue");
            edt1.setType(TypeEmploi.COURS);
            edt1.setActif(true);
            edt1.setPeriodicite(Periodicite.HEBDOMADAIRE);
            edt1.setDescription("Cours d'Algèbre linéaire");
            edt1.setAnneeScolaire(annee);
            emploiDuTempsRepository.save(edt1);

            // Mardi : Conception Logicielle 10h45 - 12h45
            EmploiDuTemps edt2 = new EmploiDuTemps();
            edt2.setClasse(classe);
            edt2.setEnseignant(prof);
            edt2.setMatiere(mat2);
            edt2.setJours(new HashSet<>(Arrays.asList(JourSemaine.MARDI)));
            edt2.setHeureDebut(LocalTime.of(10, 45));
            edt2.setHeureFin(LocalTime.of(12, 45));
            edt2.setDateDebut(LocalDate.of(2025, 9, 1));
            edt2.setDateFin(LocalDate.of(2026, 8, 31));
            edt2.setCouleur("orange");
            edt2.setType(TypeEmploi.COURS);
            edt2.setActif(true);
            edt2.setPeriodicite(Periodicite.HEBDOMADAIRE);
            edt2.setDescription("Cours de Conception UML et Design Patterns");
            edt2.setAnneeScolaire(annee);
            emploiDuTempsRepository.save(edt2);

            // Mercredi : Base de données 14h00 - 16h00
            EmploiDuTemps edt3 = new EmploiDuTemps();
            edt3.setClasse(classe);
            edt3.setEnseignant(prof);
            edt3.setMatiere(mat3);
            edt3.setJours(new HashSet<>(Arrays.asList(JourSemaine.MERCREDI)));
            edt3.setHeureDebut(LocalTime.of(14, 0));
            edt3.setHeureFin(LocalTime.of(16, 0));
            edt3.setDateDebut(LocalDate.of(2025, 9, 1));
            edt3.setDateFin(LocalDate.of(2026, 8, 31));
            edt3.setCouleur("green");
            edt3.setType(TypeEmploi.COURS);
            edt3.setActif(true);
            edt3.setPeriodicite(Periodicite.HEBDOMADAIRE);
            edt3.setDescription("Cours de Base de Données Relationnelles et SQL");
            edt3.setAnneeScolaire(annee);
            emploiDuTempsRepository.save(edt3);

            // 11. Séances
            // Séance 1 : Passée (Hier) - Algèbre
            Seance seance1 = new Seance();
            seance1.setDate(LocalDate.now().minusDays(1));
            seance1.setHeureDebut(LocalTime.of(8, 30));
            seance1.setHeureFin(LocalTime.of(10, 30));
            seance1.setStatut(StatutSeance.TERMINEE);
            seance1.setDateCreation(LocalDateTime.now().minusDays(1));
            seance1.setDateModification(LocalDateTime.now().minusDays(1));
            seance1.setMatiere(mat1.getNom());
            seance1.setAffectation(aff);
            seance1.setAnneeScolaire(annee);
            seance1 = seanceRepository.save(seance1);

            // Séance 2 : Planifiée (Aujourd'hui) - Conception Logicielle
            Seance seance2 = new Seance();
            seance2.setDate(LocalDate.now());
            seance2.setHeureDebut(LocalTime.of(10, 45));
            seance2.setHeureFin(LocalTime.of(12, 45));
            seance2.setStatut(StatutSeance.PLANIFIEE);
            seance2.setDateCreation(LocalDateTime.now());
            seance2.setDateModification(LocalDateTime.now());
            seance2.setMatiere(mat2.getNom());
            seance2.setAffectation(aff);
            seance2.setAnneeScolaire(annee);
            seance2 = seanceRepository.save(seance2);

            // 12. Appels (Présence sur la séance passée)
            Appel ap1 = new Appel();
            ap1.setSeance(seance1);
            ap1.setEtudiant(etu1);
            ap1.setStatut(StatutPresence.PRESENT);
            ap1.setMinutesRetard(0);
            ap1.setJustifie(false);
            appelRepository.save(ap1);

            Appel ap2 = new Appel();
            ap2.setSeance(seance1);
            ap2.setEtudiant(etu2);
            ap2.setStatut(StatutPresence.ABSENT);
            ap2.setMinutesRetard(0);
            ap2.setJustifie(false);
            appelRepository.save(ap2);

            // 13. Notes (Hier sur Algèbre)
            Note note1 = new Note();
            note1.setEtudiant(etu1);
            note1.setAffectation(aff);
            note1.setAnneeScolaire(annee);
            note1.setMatiere(mat1);
            note1.setValeur(15.5);
            note1.setCoefficient(1.0);
            note1.setType(TypeNote.DEVOIR);
            note1.setPeriode(1);
            note1.setTypePeriode(TypePeriode.SEMESTRE);
            note1.setDateEvaluation(LocalDate.now().minusDays(1));
            noteRepository.save(note1);

            Note note2 = new Note();
            note2.setEtudiant(etu2);
            note2.setAffectation(aff);
            note2.setAnneeScolaire(annee);
            note2.setMatiere(mat1);
            note2.setValeur(11.0);
            note2.setCoefficient(1.0);
            note2.setType(TypeNote.DEVOIR);
            note2.setPeriode(1);
            note2.setTypePeriode(TypePeriode.SEMESTRE);
            note2.setDateEvaluation(LocalDate.now().minusDays(1));
            noteRepository.save(note2);

            // 14. Paiements (Frais d'inscription de Sall Moussa)
            Paiement pai = new Paiement();
            pai.setInscription(ins1);
            pai.setMontant(50000.0);
            pai.setDatePaiement(LocalDate.now().minusDays(5));
            pai.setModePaiement(ModePaiement.WAVE);
            pai.setReference("TXN984719842");
            paiementRepository.save(pai);

            // 15. Messages
            Message msg1 = new Message();
            msg1.setExpediteur(prof);
            msg1.setDestinataire(parent);
            msg1.setContenu("Bonjour, je vous informe que le cours d'Algèbre de lundi s'est bien déroulé.");
            msg1.setDateEnvoi(LocalDateTime.now().minusDays(2));
            msg1.setLu(true);
            messageRepository.save(msg1);

            Message msg2 = new Message();
            msg2.setExpediteur(parent);
            msg2.setDestinataire(prof);
            msg2.setContenu("Merci beaucoup pour l'information, Monsieur.");
            msg2.setDateEnvoi(LocalDateTime.now().minusDays(1));
            msg2.setLu(false);
            messageRepository.save(msg2);

            // 16. Bulletins
            Bulletin bul = new Bulletin();
            bul.setEtudiant(etu1);
            bul.setClasse(classe);
            bul.setAnneeScolaire(annee);
            bul.setPeriode(1);
            bul.setTypePeriode(TypePeriode.SEMESTRE);
            bul.setMoyenneGenerale(15.5);
            bul.setRang(1);
            bul.setAppreciation("Excellent travail, continuez ainsi.");
            bul.setDateGeneration(LocalDate.now().minusDays(1));
            bul = bulletinRepository.save(bul);

            // 17. Categorie de dépense et dépense
            CategorieDepense cat = new CategorieDepense();
            cat.setNom("Fournitures");
            cat.setDescription("Achat de matériel de bureau et craies");
            cat = categorieDepenseRepository.save(cat);

            Depense dep = new Depense();
            dep.setLibelle("Achat de feutres pour tableaux");
            dep.setMontant(15000.0);
            dep.setDateDepense(LocalDate.now().minusDays(4));
            dep.setDescription("Lot de 50 feutres effaçables");
            dep.setModePaiement("ESPECES");
            dep.setDateCreation(LocalDate.now().minusDays(4));
            dep.setUtilisateur(admin);
            dep.setCategorieDepense(cat);
            dep.setAnneeScolaire(annee);
            depenseRepository.save(dep);

            log.info("Base de données alimentée avec succès (Jeu de données 1) !");
        }

        // === JEU DE DONNÉES 2 ===
        {
            // 2. Créer une filière
            Filiere filiere = new Filiere();
            filiere.setNom("Générale");
            filiere.setActif(true);
            filiere = filiereRepository.save(filiere);

            // 3. Créer des classes
            Classe classe3 = new Classe();
            classe3.setNom("3ème");
            classe3.setFiliere(filiere);
            classe3 = classeRepository.save(classe3);

            Classe classe5 = new Classe();
            classe5.setNom("5ème");
            classe5.setFiliere(filiere);
            classe5 = classeRepository.save(classe5);

            // 4. Créer des matières
            Matiere maths = new Matiere();
            maths.setNom("Mathématiques");
            maths = matiereRepository.save(maths);

            Matiere francais = new Matiere();
            francais.setNom("Français");
            francais = matiereRepository.save(francais);

            Matiere physique = new Matiere();
            physique.setNom("Physique-Chimie");
            physique = matiereRepository.save(physique);

            Matiere histoire = new Matiere();
            histoire.setNom("Histoire-Géo");
            histoire = matiereRepository.save(histoire);

            // 5. Créer des enseignants
            Enseignant profMaths = new Enseignant();
            profMaths.setNom("Dupont");
            profMaths.setPrenom("Jean");
            profMaths.setEmail("jean.dupont@ecole.fr");
            profMaths.setTelephone("77123456");
            profMaths.setPassword(passwordEncoder.encode("password"));
            profMaths.setRole(Role.ENSEIGNANT);
            profMaths.setSpecialite("Mathématiques");
            profMaths.setAdresse("Bamako, Mali");
            profMaths = enseignantRepository.save(profMaths);

            Enseignant profFrancais = new Enseignant();
            profFrancais.setNom("Martin");
            profFrancais.setPrenom("Marie");
            profFrancais.setEmail("marie.martin@ecole.fr");
            profFrancais.setTelephone("77123457");
            profFrancais.setPassword(passwordEncoder.encode("password"));
            profFrancais.setRole(Role.ENSEIGNANT);
            profFrancais.setSpecialite("Français");
            profFrancais.setAdresse("Bamako, Mali");
            profFrancais = enseignantRepository.save(profFrancais);

            // 6. Créer un parent
            Parent parent = new Parent();
            parent.setNom("Diallo");
            parent.setPrenom("Moussa");
            parent.setEmail("parent2@unigest.com");
            parent.setTelephone("76432109");
            parent.setPassword(passwordEncoder.encode("password"));
            parent.setRole(Role.PARENT);
            parent.setAdresse("Bamako, Mali");
            parent = parentRepository.save(parent);

            // 6b. Créer un admin
            Admin admin = new Admin();
            admin.setNom("Admin");
            admin.setPrenom("Super");
            admin.setEmail("admin2@unigest.com");
            admin.setTelephone("76000000");
            admin.setPassword(passwordEncoder.encode("adminpass"));
            admin.setRole(Role.ADMIN);
            admin = (Admin) utilisateurRepository.save(admin);

            // 7. Créer des étudiants (enfants)
            Etudiant aboubacra = new Etudiant();
            aboubacra.setNom("Diallo");
            aboubacra.setPrenom("Mariam");
            aboubacra.setEmail("mariam.diallo@ecole.fr");
            aboubacra.setTelephone("76432110");
            aboubacra.setPassword("password");
            aboubacra.setDateNaissance(LocalDate.of(2012, 3, 15));
            aboubacra.setParent(parent);
            aboubacra = etudiantService.creerEtudiant(aboubacra);

            Etudiant aicha = new Etudiant();
            aicha.setNom("Diallo");
            aicha.setPrenom("Sékou");
            aicha.setEmail("sekou.diallo@ecole.fr");
            aicha.setTelephone("76432111");
            aicha.setPassword("password");
            aicha.setDateNaissance(LocalDate.of(2014, 9, 22));
            aicha.setParent(parent);
            aicha = etudiantService.creerEtudiant(aicha);

            // 8. Inscrire les étudiants dans leurs classes respectives
            Inscription inscAboubacra = new Inscription();
            inscAboubacra.setEtudiant(aboubacra);
            inscAboubacra.setClasse(classe3);
            inscAboubacra.setAnneeScolaire(annee);
            inscAboubacra.setDateInscription(LocalDate.now());
            inscAboubacra.setStatut("INSCRIT");
            inscriptionRepository.save(inscAboubacra);

            Inscription inscAicha = new Inscription();
            inscAicha.setEtudiant(aicha);
            inscAicha.setClasse(classe5);
            inscAicha.setAnneeScolaire(annee);
            inscAicha.setDateInscription(LocalDate.now());
            inscAicha.setStatut("INSCRIT");
            inscriptionRepository.save(inscAicha);

            // 9. Créer des affectations d'enseignants
            Affectation affMaths3 = new Affectation();
            affMaths3.setEnseignant(profMaths);
            affMaths3.setClasse(classe3);
            affMaths3.setAnneeScolaire(annee);
            affMaths3.setMatieres(Arrays.asList(maths));
            affMaths3.setDateCreation(LocalDate.now());
            affMaths3 = affectationRepository.save(affMaths3);

            Affectation affFrancais3 = new Affectation();
            affFrancais3.setEnseignant(profFrancais);
            affFrancais3.setClasse(classe3);
            affFrancais3.setAnneeScolaire(annee);
            affFrancais3.setMatieres(Arrays.asList(francais));
            affFrancais3.setDateCreation(LocalDate.now());
            affFrancais3 = affectationRepository.save(affFrancais3);

            // 10. Créer des séances de cours (Emploi du temps)
            // Lundi Mathématiques 08:00 - 10:00 (Classe 3ème)
            Seance seance1 = new Seance();
            seance1.setDate(LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY)));
            seance1.setHeureDebut(LocalTime.of(8, 0));
            seance1.setHeureFin(LocalTime.of(10, 0));
            seance1.setStatut(StatutSeance.TERMINEE);
            seance1.setMatiere("Mathématiques");
            seance1.setAffectation(affMaths3);
            seance1.setAnneeScolaire(annee);
            seance1.setDateCreation(LocalDateTime.now());
            seance1 = seanceRepository.save(seance1);

            // Lundi Français 10:15 - 12:15
            Seance seance2 = new Seance();
            seance2.setDate(LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY)));
            seance2.setHeureDebut(LocalTime.of(10, 15));
            seance2.setHeureFin(LocalTime.of(12, 15));
            seance2.setStatut(StatutSeance.TERMINEE);
            seance2.setMatiere("Français");
            seance2.setAffectation(affFrancais3);
            seance2.setAnneeScolaire(annee);
            seance2.setDateCreation(LocalDateTime.now());
            seance2 = seanceRepository.save(seance2);

            // Mardi Mathématiques 08:00 - 10:00
            Seance seance3 = new Seance();
            seance3.setDate(LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.TUESDAY)));
            seance3.setHeureDebut(LocalTime.of(8, 0));
            seance3.setHeureFin(LocalTime.of(10, 0));
            seance3.setStatut(StatutSeance.PLANIFIEE);
            seance3.setMatiere("Mathématiques");
            seance3.setAffectation(affMaths3);
            seance3.setAnneeScolaire(annee);
            seance3.setDateCreation(LocalDateTime.now());
            seance3 = seanceRepository.save(seance3);

            // 11. Notes d'évaluations
            // Aboubacra
            Note n1 = new Note();
            n1.setEtudiant(aboubacra);
            n1.setAffectation(affMaths3);
            n1.setAnneeScolaire(annee);
            n1.setMatiere(maths);
            n1.setValeur(15.5);
            n1.setCoefficient(2.0);
            n1.setType(TypeNote.DEVOIR);
            n1.setPeriode(1);
            n1.setTypePeriode(TypePeriode.TRIMESTRE);
            n1.setDateEvaluation(LocalDate.now().minusDays(10));
            noteRepository.save(n1);

            Note n2 = new Note();
            n2.setEtudiant(aboubacra);
            n2.setAffectation(affFrancais3);
            n2.setAnneeScolaire(annee);
            n2.setMatiere(francais);
            n2.setValeur(14.0);
            n2.setCoefficient(2.0);
            n2.setType(TypeNote.DEVOIR);
            n2.setPeriode(1);
            n2.setTypePeriode(TypePeriode.TRIMESTRE);
            n2.setDateEvaluation(LocalDate.now().minusDays(8));
            noteRepository.save(n2);

            Note n3 = new Note();
            n3.setEtudiant(aboubacra);
            n3.setAffectation(affMaths3);
            n3.setAnneeScolaire(annee);
            n3.setMatiere(maths);
            n3.setValeur(16.5);
            n3.setCoefficient(1.0);
            n3.setType(TypeNote.INTERROGATION);
            n3.setPeriode(1);
            n3.setTypePeriode(TypePeriode.TRIMESTRE);
            n3.setDateEvaluation(LocalDate.now().minusDays(5));
            noteRepository.save(n3);

            // Aicha (Mêmes matières, mais dans sa classe de 5ème - on simule quelques notes directement)
            Note n4 = new Note();
            n4.setEtudiant(aicha);
            n4.setAffectation(affMaths3); // affectation simplifiée pour le seeder
            n4.setAnneeScolaire(annee);
            n4.setMatiere(maths);
            n4.setValeur(12.8);
            n4.setCoefficient(2.0);
            n4.setType(TypeNote.DEVOIR);
            n4.setPeriode(1);
            n4.setTypePeriode(TypePeriode.TRIMESTRE);
            n4.setDateEvaluation(LocalDate.now().minusDays(7));
            noteRepository.save(n4);

            // 12. Appels et Absences
            Appel a1 = new Appel();
            a1.setSeance(seance1);
            a1.setEtudiant(aboubacra);
            a1.setStatut(StatutPresence.ABSENT);
            a1.setMinutesRetard(0);
            a1.setMotif("Maladie");
            a1.setJustifie(true);
            a1.setDateJustification(LocalDateTime.now().minusDays(1));
            appelRepository.save(a1);

            Appel a2 = new Appel();
            a2.setSeance(seance2);
            a2.setEtudiant(aboubacra);
            a2.setStatut(StatutPresence.RETARD);
            a2.setMinutesRetard(15);
            a2.setMotif("Problème de transport");
            a2.setJustifie(true);
            a2.setDateJustification(LocalDateTime.now().minusDays(1));
            appelRepository.save(a2);

            // Une absence non justifiée pour Aicha
            Appel a3 = new Appel();
            a3.setSeance(seance1);
            a3.setEtudiant(aicha);
            a3.setStatut(StatutPresence.ABSENT);
            a3.setMinutesRetard(0);
            a3.setJustifie(false);
            appelRepository.save(a3);

            log.info("Seeding de la base de données terminé avec succès (Jeu de données 2) !");
            log.info("Identifiants Parent de test: parent2@unigest.com / password ou Téléphone: 76432109 / password");
        }

        // === JEU DE DONNÉES 3 ===
        {
            // Parent créé EN PREMIER (obligatoire avant l'étudiant)
            Parent parent3 = new Parent();
            parent3.setNom("Ba");
            parent3.setPrenom("Amadou");
            parent3.setEmail("parent3@unigest.com");
            parent3.setTelephone("775000001");
            parent3.setPassword(encodedPassword);
            parent3.setRole(Role.PARENT);
            parent3.setActif(true);
            parent3.setAdresse("Dakar Médina");
            parent3 = parentRepository.save(parent3);

            // Etudiant créé APRÈS le parent et lié à lui
            Etudiant etu3 = new Etudiant();
            etu3.setNom("Ba");
            etu3.setPrenom("Ibrahima");
            etu3.setEmail("etudiant3@unigest.com");
            etu3.setTelephone("775000002");
            etu3.setPassword(encodedPassword);
            etu3.setRole(Role.ETUDIANT);
            etu3.setActif(true);
            etu3.setMatricule("MAT003");
            etu3.setDateNaissance(LocalDate.of(2001, 3, 20));
            etu3.setParent(parent3);
            etudiantRepository.save(etu3);

            log.info("Seeding terminé (Jeu de données 3) !");
            log.info("Identifiants: parent3@unigest.com / 123456 | etudiant3@unigest.com / 123456");
        }
    }
}





// @Component
// @Order(1)
// @RequiredArgsConstructor
// @Slf4j
// public class DatabaseSeeder implements ApplicationRunner {

//     private final UtilisateurRepository utilisateurRepository;
//     private final ResourceLoader resourceLoader;
//     private final DataSource dataSource;

//     @Override
//     public void run(ApplicationArguments args) throws Exception {
//         if (utilisateurRepository.count() > 0) {
//             log.info("Base déjà initialisée ({} utilisateur(s)), skip data_insert.sql", utilisateurRepository.count());
//             return;
//         }

//         Resource script = resourceLoader.getResource("classpath:data_insert.sql");
//         if (!script.exists()) {
//             log.info("Fichier data_insert.sql non trouvé, skip l'initialisation des données de test");
//             return;
//         }

//         ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
//         populator.addScript(script);
//         populator.setSeparator(";");
//         populator.execute(dataSource);

//         log.info("Données de test chargées depuis data_insert.sql");
//     }
// }
