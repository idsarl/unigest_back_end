package gestion.scolaire.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gestion.scolaire.dto.NoteBatchRequest;
import gestion.scolaire.event.NoteChangedEvent;
import gestion.scolaire.model.Affectation;
import gestion.scolaire.model.AnneeScolaire;
import gestion.scolaire.model.ClasseMatiere;
import gestion.scolaire.model.Etudiant;
import gestion.scolaire.model.Matiere;
import gestion.scolaire.model.Note;
import gestion.scolaire.model.TypeNote;
import gestion.scolaire.model.TypePeriode;
import gestion.scolaire.repository.AffectationRepository;
import gestion.scolaire.repository.ClasseMatiereRepository;
import gestion.scolaire.repository.EtudiantRepository;
import gestion.scolaire.repository.MatiereRepository;
import gestion.scolaire.repository.NoteRepository;
import lombok.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoteService {

        private final NoteRepository noteRepository;
        private final EtudiantRepository etudiantRepository;
        private final AffectationRepository affectationRepository;
        private final MatiereRepository matiereRepository;
        private final ClasseMatiereRepository classeMatiereRepository;
        private final AnneeScolaireService anneeScolaireService;
        private final ApplicationEventPublisher eventPublisher;

        /**
         * Ajouter une note 
         */
        @Transactional
        public Note ajouterNote(
                        Long etudiantId,
                        Long affectationId,
                        Long matiereId,
                        double valeur,
                        TypeNote type,
                        Integer periode,
                        TypePeriode typePeriode,
                        LocalDate dateEvaluation) {

                if (valeur < 0 || valeur > 20) {
                        throw new RuntimeException("La note doit être comprise entre 0 et 20");
                }

                Etudiant etudiant = etudiantRepository.findById(etudiantId)
                                .orElseThrow(() -> new RuntimeException("Étudiant introuvable"));

                Affectation affectation = affectationRepository.findById(affectationId)
                                .orElseThrow(() -> new RuntimeException("Affectation introuvable"));

                Matiere matiere = matiereRepository.findById(matiereId)
                                .orElseThrow(() -> new RuntimeException("Matière introuvable"));

                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                boolean existe = noteRepository
                                .existsByEtudiantIdAndAffectationIdAndAnneeScolaireIdAndMatiereIdAndPeriodeAndTypeAndTypePeriode(
                                                etudiantId,
                                                affectationId,
                                                anneeActive.getId(),
                                                matiereId,
                                                periode,
                                                type,
                                                typePeriode);

                if (existe) {
                        throw new RuntimeException("Cette note existe déjà pour cet étudiant dans cette période");
                }

                ClasseMatiere classeMatiere = classeMatiereRepository
                                .findByClasseIdAndMatiereId(
                                                affectation.getClasse().getId(),
                                                matiereId)
                                .orElse(null);

                double coefficient = (classeMatiere != null) ? classeMatiere.getCoefficient() : 1.0;

                Note note = new Note();
                note.setEtudiant(etudiant);
                note.setAffectation(affectation);
                note.setAnneeScolaire(anneeActive);
                note.setMatiere(matiere);
                note.setValeur(valeur);
                note.setCoefficient(coefficient);
                note.setType(type);
                note.setPeriode(periode);
                note.setTypePeriode(typePeriode);
                
                if (dateEvaluation != null) {
                        note.setDateEvaluation(dateEvaluation);
                } else {
                        note.setDateEvaluation(LocalDate.now());
                }

                Note saved = noteRepository.save(note);
                eventPublisher.publishEvent(new NoteChangedEvent(etudiantId, periode, typePeriode));
                return saved;
        }

        /**
         * Ajouter plusieurs notes
         */
        @Transactional
        public List<Note> ajouterNotesBatch(List<NoteBatchRequest> requests) {
                List<Note> notes = new ArrayList<>();

                for (NoteBatchRequest request : requests) {
                        Note note = ajouterNote(
                                        request.getEtudiantId(),
                                        request.getAffectationId(),
                                        request.getMatiereId(),
                                        request.getValeur(),
                                        request.getType(),
                                        request.getPeriode(),
                                        request.getTypePeriode(),
                                        request.getDateEvaluation());

                        notes.add(note);
                }

                return notes;
        }

        /**
         * Modifier une note
         */
        @Transactional
        public Note modifierNote(
                        Long noteId,
                        double valeur,
                        TypeNote type) {

                if (valeur < 0 || valeur > 20) {
                        throw new RuntimeException("La note doit être comprise entre 0 et 20");
                }

                Note note = noteRepository.findById(noteId)
                                .orElseThrow(() -> new RuntimeException("Note introuvable"));

                note.setValeur(valeur);
                note.setType(type);

                Note saved = noteRepository.save(note);
                eventPublisher.publishEvent(
                                new NoteChangedEvent(saved.getEtudiant().getId(), saved.getPeriode(), saved.getTypePeriode()));
                return saved;
        }

        /**
         * Supprimer une note
         */
        @Transactional
        public void supprimerNote(Long noteId) {
                Note note = getNoteById(noteId);
                Long etudiantId = note.getEtudiant().getId();
                Integer periode = note.getPeriode();
                TypePeriode typePeriode = note.getTypePeriode();

                noteRepository.delete(note);
                eventPublisher.publishEvent(new NoteChangedEvent(etudiantId, periode, typePeriode));
        }

        /**
         * Récupérer une note
         */
        public Note getNoteById(Long noteId) {
                return noteRepository.findById(noteId)
                                .orElseThrow(() -> new RuntimeException("Note introuvable"));
        }

        /**
         * Notes d’un étudiant
         */
        public List<Note> getNotesEtudiant(Long etudiantId) {
                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                return noteRepository.findByEtudiantIdAndAnneeScolaireId(
                                etudiantId,
                                anneeActive.getId());
        }

        /**
         * Notes par classe et période
         */
        // public List<Note> getNotesParClasseEtPeriode(
        //                 Long classeId,
        //                 Long anneeScolaireId,
        //                 Integer periode,
        //                 TypePeriode typePeriode) {

        //         return noteRepository.findByClasseAndPeriode(
        //                         classeId,
        //                         anneeScolaireId,
        //                         periode,
        //                         typePeriode);
        // }

        /**
         * Notes étudiant par période
         */
        public List<Note> getNotesEtudiantPeriode(
                        Long etudiantId,
                        Integer periode,
                        TypePeriode typePeriode) {

                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                return noteRepository
                                .findByEtudiantIdAndAnneeScolaireIdAndPeriodeAndTypePeriode(
                                                etudiantId,
                                                anneeActive.getId(),
                                                periode,
                                                typePeriode);
        }

        public List<Note> getNotesEtudiantPeriode(
                        Long etudiantId,
                        Integer periode,
                        TypePeriode typePeriode,
                        Long anneeScolaireId) {
                return noteRepository.findByEtudiantIdAndAnneeScolaireIdAndPeriodeAndTypePeriode(
                                etudiantId, anneeScolaireId, periode, typePeriode);
        }

        /**
         * Notes par affectation
         */
        public List<Note> getNotesParAffectation(Long affectationId) {
                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                return noteRepository.findByAffectationIdAndAnneeScolaireId(
                                affectationId,
                                anneeActive.getId());
        }

        /**
         * Notes par période
         */
        public List<Note> getNotesParPeriode(
                        Long anneeScolaireId,
                        Integer periode,
                        TypePeriode typePeriode) {

                return noteRepository.findByAnneeScolaireIdAndPeriodeAndTypePeriode(
                                anneeScolaireId,
                                periode,
                                typePeriode);
        }

        /**
         * Notes période active
         */
        public List<Note> getNotesParPeriodeActive(
                        Integer periode,
                        TypePeriode typePeriode) {

                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                return noteRepository.findByAnneeScolaireIdAndPeriodeAndTypePeriode(
                                anneeActive.getId(),
                                periode,
                                typePeriode);
        }

        public List<Note> getNotesParClasseEtPeriode(
                        Long classeId,
                        Long anneeScolaireId,
                        Integer periode,
                        TypePeriode typePeriode) {

                return noteRepository.findByAffectationClasseIdAndAnneeScolaireIdAndPeriodeAndTypePeriode(
                                classeId,
                                anneeScolaireId,
                                periode,
                                typePeriode);
        }

        /**
         * Notes par affectation et période
         */
        public List<Note> getNotesParAffectationEtPeriode(
                        Long affectationId,
                        Integer periode,
                        TypePeriode typePeriode) {

                AnneeScolaire anneeActive = anneeScolaireService.getAnneeCourante();

                return noteRepository
                                .findByAffectationIdAndAnneeScolaireIdAndPeriodeAndTypePeriode(
                                                affectationId,
                                                anneeActive.getId(),
                                                periode,
                                                typePeriode);
        }

        /**
         * Moyenne générale pondérée par matière.
         *
         * Formule correcte :
         *   1. Pour chaque matière → moyenne_matiere = SUM(valeurs) / nb_notes
         *   2. moyenne_generale = SUM(moyenne_matiere × coeff) / SUM(coeff)
         *
         * L'ancienne formule SUM(valeur×coeff)/SUM(coeff) était fausse
         * car le coefficient d'une matière était comptabilisé autant de fois
         * qu'il y avait de notes pour cette matière.
         */
        public double calculerMoyenneEtudiant(
                        Long etudiantId,
                        Integer periode,
                        TypePeriode typePeriode) {

                List<Note> notes = getNotesEtudiantPeriode(etudiantId, periode, typePeriode);

                if (notes.isEmpty()) {
                        return 0;
                }

                // Grouper les notes par matière
                Map<Long, List<Note>> parMatiere = notes.stream()
                                .collect(Collectors.groupingBy(n -> n.getMatiere().getId()));

                double totalPondere   = 0;
                double totalCoeff     = 0;

                for (Map.Entry<Long, List<Note>> entry : parMatiere.entrySet()) {
                        List<Note> notesMatiere = entry.getValue();

                        // Moyenne simple de toutes les notes de cette matière
                        double moyenneMatiere = notesMatiere.stream()
                                        .mapToDouble(Note::getValeur)
                                        .average()
                                        .orElse(0);

                        // Le coefficient est identique pour toutes les notes de la même matière
                        double coeff = notesMatiere.get(0).getCoefficient();

                        totalPondere += moyenneMatiere * coeff;
                        totalCoeff   += coeff;
                }

                return totalCoeff > 0 ? totalPondere / totalCoeff : 0;
        }
}
