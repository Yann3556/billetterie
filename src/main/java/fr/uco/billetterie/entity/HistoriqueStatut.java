package fr.uco.billetterie.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Une ligne par changement de statut d'une reservation. */
@Entity
@Table(name = "historique_statut")
public class HistoriqueStatut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    /** Vide pour la creation de la reservation. */
    @Enumerated(EnumType.STRING)
    @Column(name = "ancien_statut", length = 20)
    private StatutReservation ancienStatut;

    @Enumerated(EnumType.STRING)
    @Column(name = "nouveau_statut", nullable = false, length = 20)
    private StatutReservation nouveauStatut;

    @Column(name = "date_changement", nullable = false)
    private LocalDateTime dateChangement;

    /** Email de la personne a l'origine du changement. */
    @Column(nullable = false, length = 150)
    private String auteur;

    @Column(nullable = false, length = 200)
    private String motif;

    protected HistoriqueStatut() {
        // requis par JPA
    }

    public HistoriqueStatut(Reservation reservation, StatutReservation ancienStatut, StatutReservation nouveauStatut,
            String auteur, String motif) {
        this.reservation = reservation;
        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.auteur = auteur;
        this.motif = motif;
        this.dateChangement = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public StatutReservation getAncienStatut() {
        return ancienStatut;
    }

    public StatutReservation getNouveauStatut() {
        return nouveauStatut;
    }

    public LocalDateTime getDateChangement() {
        return dateChangement;
    }

    public String getAuteur() {
        return auteur;
    }

    public String getMotif() {
        return motif;
    }
}
