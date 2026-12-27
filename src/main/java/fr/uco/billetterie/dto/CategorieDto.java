package fr.uco.billetterie.dto;

import java.math.BigDecimal;

import fr.uco.billetterie.entity.CategorieBillet;

public record CategorieDto(Long id, String nom, BigDecimal tarif, int nbPlaces, int placesRestantes) {

    public static CategorieDto de(CategorieBillet c) {
        return new CategorieDto(c.getId(), c.getNom(), c.getTarif(), c.getNbPlaces(), c.getPlacesRestantes());
    }
}
