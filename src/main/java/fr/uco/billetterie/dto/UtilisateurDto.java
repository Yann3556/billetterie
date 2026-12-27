package fr.uco.billetterie.dto;

import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.Utilisateur;

public record UtilisateurDto(Long id, String nom, String email, Role role, boolean gestionnaire) {

    public static UtilisateurDto de(Utilisateur u) {
        return new UtilisateurDto(u.getId(), u.getNom(), u.getEmail(), u.getRole(), u.getRole() != Role.CLIENT);
    }
}
