package fr.uco.billetterie.dto;

import fr.uco.billetterie.entity.Lieu;

public record LieuDto(Long id, String nom, String adresse, String ville, int capacite) {

    public static LieuDto de(Lieu l) {
        return new LieuDto(l.getId(), l.getNom(), l.getAdresse(), l.getVille(), l.getCapacite());
    }
}
