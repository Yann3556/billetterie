package fr.uco.billetterie.dto;

import java.math.BigDecimal;
import java.util.List;

/** Bilan des ventes d'un evenement (reservations confirmees uniquement). */
public record VentesDto(Long evenementId, String evenementNom, int capaciteMax, int billetsVendus,
        int tauxRemplissage, BigDecimal chiffreAffaires, List<LigneVente> categories) {

    public record LigneVente(Long categorieId, String categorie, BigDecimal tarif, int nbPlaces, int vendus,
            int restantes, BigDecimal chiffreAffaires) {
    }
}
