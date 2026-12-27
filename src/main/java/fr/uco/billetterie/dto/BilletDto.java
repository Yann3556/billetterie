package fr.uco.billetterie.dto;

import java.math.BigDecimal;

import fr.uco.billetterie.entity.Billet;

public record BilletDto(String code, String categorie, BigDecimal prix) {

    public static BilletDto de(Billet b) {
        return new BilletDto(b.getCode(), b.getCategorie().getNom(), b.getPrix());
    }
}
