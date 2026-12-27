package fr.uco.billetterie.batch;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import fr.uco.billetterie.entity.Reservation;
import fr.uco.billetterie.entity.StatutReservation;

/** Structure d'une reservation dans le fichier JSON exporte (voir docs/EXPORT.md). */
public record ReservationExport(Long id, LocalDateTime dateReservation, StatutReservation statut,
        BigDecimal montantTotal, Client client, EvenementExport evenement, List<BilletExport> billets) {

    public record Client(String nom, String email) {
    }

    public record EvenementExport(Long id, String nom, LocalDateTime date, String lieu, String ville) {
    }

    public record BilletExport(String code, String categorie, BigDecimal prix) {
    }

    public static ReservationExport de(Reservation r) {
        return new ReservationExport(r.getId(), r.getDateReservation(), r.getStatut(), r.getMontantTotal(),
                new Client(r.getClient().getNom(), r.getClient().getEmail()),
                new EvenementExport(r.getEvenement().getId(), r.getEvenement().getNom(),
                        r.getEvenement().getDateEvenement(), r.getEvenement().getLieu().getNom(),
                        r.getEvenement().getLieu().getVille()),
                r.getBillets().stream()
                        .map(b -> new BilletExport(b.getCode(), b.getCategorie().getNom(), b.getPrix())).toList());
    }
}
