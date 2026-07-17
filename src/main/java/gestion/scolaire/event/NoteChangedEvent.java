package gestion.scolaire.event;

import gestion.scolaire.model.TypePeriode;

/**
 * Publié après l'ajout, la modification ou la suppression d'une note.
 * Permet de régénérer automatiquement le bulletin de l'étudiant s'il en
 * existe déjà un pour cette période, sans créer de dépendance directe
 * entre NoteService et BulletinService.
 */
public record NoteChangedEvent(Long etudiantId, Integer periode, TypePeriode typePeriode) {
}
