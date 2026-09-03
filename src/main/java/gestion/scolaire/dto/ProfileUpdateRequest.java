package gestion.scolaire.dto;

public record ProfileUpdateRequest(
        String nom,
        String prenom,
        String email,
        String telephone,
        String currentPassword,
        String newPassword) {
}
