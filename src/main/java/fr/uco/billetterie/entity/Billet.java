package fr.uco.billetterie.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "billet")
public class Billet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Code unique a presenter a l'entree. */
    @Column(nullable = false, unique = true, length = 36)
    private String code;

    /** Prix paye : reste inchange meme si le tarif de la categorie evolue. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categorie_id", nullable = false)
    private CategorieBillet categorie;

    protected Billet() {
        // requis par JPA
    }

    public Billet(Reservation reservation, CategorieBillet categorie, BigDecimal prix) {
        this.reservation = reservation;
        this.categorie = categorie;
        this.prix = prix;
        this.code = UUID.randomUUID().toString();
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public CategorieBillet getCategorie() {
        return categorie;
    }
}
