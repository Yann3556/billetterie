package fr.uco.billetterie.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import fr.uco.billetterie.entity.Reservation;
import fr.uco.billetterie.entity.StatutReservation;

public record ReservationDto(Long id, LocalDateTime date, StatutReservation statut, BigDecimal montantTotal,
        String clientNom, String clientEmail, Long evenementId, String evenementNom, LocalDateTime evenementDate,
        String lieu, boolean annulable, List<BilletDto> billets, List<HistoriqueDto> historique) {

    public static ReservationDto de(Reservation r) {
        LocalDateTime dateEvenement = r.getEvenement().getDateEvenement();
        boolean annulable = r.getStatut() == StatutReservation.CONFIRMEE && dateEvenement.isAfter(LocalDateTime.now());
        String lieu = r.getEvenement().getLieu().getNom() + ", " + r.getEvenement().getLieu().getVille();
        return new ReservationDto(r.getId(), r.getDateReservation(), r.getStatut(), r.getMontantTotal(),
                r.getClient().getNom(), r.getClient().getEmail(), r.getEvenement().getId(), r.getEvenement().getNom(),
                dateEvenement, lieu, annulable, r.getBillets().stream().map(BilletDto::de).toList(),
                r.getHistorique().stream().map(HistoriqueDto::de).toList());
    }
}
