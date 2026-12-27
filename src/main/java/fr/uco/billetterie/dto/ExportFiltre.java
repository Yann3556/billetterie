package fr.uco.billetterie.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import fr.uco.billetterie.entity.StatutReservation;

/** Criteres de l'export Batch. Un critere vide n'est pas applique. */
public class ExportFiltre {

    private Long evenementId;
    private StatutReservation statut;

    /** Date de reservation minimale (incluse). */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate du;

    /** Date de reservation maximale (incluse). */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate au;

    public Long getEvenementId() {
        return evenementId;
    }

    public void setEvenementId(Long evenementId) {
        this.evenementId = evenementId;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public void setStatut(StatutReservation statut) {
        this.statut = statut;
    }

    public LocalDate getDu() {
        return du;
    }

    public void setDu(LocalDate du) {
        this.du = du;
    }

    public LocalDate getAu() {
        return au;
    }

    public void setAu(LocalDate au) {
        this.au = au;
    }
}
