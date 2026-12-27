package fr.uco.billetterie.dto;

public record ExportResultat(String statut, long nbReservations, String fichierReservations,
        String fichierStatistiques) {
}
