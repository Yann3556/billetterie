package fr.uco.billetterie.dto;

import java.time.LocalDateTime;

import fr.uco.billetterie.entity.HistoriqueStatut;
import fr.uco.billetterie.entity.StatutReservation;

public record HistoriqueDto(StatutReservation ancienStatut, StatutReservation nouveauStatut, LocalDateTime date,
        String auteur, String motif) {

    public static HistoriqueDto de(HistoriqueStatut h) {
        return new HistoriqueDto(h.getAncienStatut(), h.getNouveauStatut(), h.getDateChangement(), h.getAuteur(),
                h.getMotif());
    }
}
