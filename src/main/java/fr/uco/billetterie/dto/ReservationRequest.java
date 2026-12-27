package fr.uco.billetterie.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ReservationRequest(
        @NotNull(message = "L'événement est obligatoire") Long evenementId,
        @NotEmpty(message = "Choisissez au moins un billet") List<@Valid Ligne> lignes) {

    public record Ligne(
            @NotNull(message = "La catégorie est obligatoire") Long categorieId,
            @NotNull(message = "La quantité est obligatoire")
            @Min(value = 1, message = "La quantité doit être au moins 1") Integer quantite) {
    }
}
