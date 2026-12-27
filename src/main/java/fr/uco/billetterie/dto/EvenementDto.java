package fr.uco.billetterie.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import fr.uco.billetterie.entity.Evenement;
import fr.uco.billetterie.entity.StatutEvenement;

/** reservable : evenement publie, a venir, avec au moins une place dans une categorie. */
public record EvenementDto(Long id, String nom, String description, LocalDateTime date, StatutEvenement statut,
        LieuDto lieu, String organisateur, int capaciteMax, int placesRestantes, BigDecimal prixMin,
        boolean reservable, List<CategorieDto> categories) {

    public static EvenementDto de(Evenement e) {
        List<CategorieDto> categories = e.getCategories().stream().map(CategorieDto::de).toList();
        BigDecimal prixMin = categories.stream().map(CategorieDto::tarif).min(Comparator.naturalOrder()).orElse(null);
        boolean reservable = e.getStatut() == StatutEvenement.PUBLIE
                && e.getDateEvenement().isAfter(LocalDateTime.now())
                && categories.stream().anyMatch(c -> c.placesRestantes() > 0);
        return new EvenementDto(e.getId(), e.getNom(), e.getDescription(), e.getDateEvenement(), e.getStatut(),
                LieuDto.de(e.getLieu()), e.getOrganisateur().getNom(), e.getCapaciteMax(), e.getPlacesRestantes(),
                prixMin, reservable, categories);
    }
}
