package fr.uco.billetterie.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Check;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "categorie_billet",
        uniqueConstraints = @UniqueConstraint(name = "uk_categorie_evenement_nom", columnNames = {"evenement_id", "nom"}))
@Check(constraints = "places_reservees >= 0 and places_reservees <= nb_places and tarif >= 0")
public class CategorieBillet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evenement_id", nullable = false)
    private Evenement evenement;

    @Column(nullable = false, length = 50)
    private String nom;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal tarif;

    @Column(name = "nb_places", nullable = false)
    private int nbPlaces;

    /** Compteur modifie uniquement par CategorieBilletRepository (UPDATE conditionnel). */
    @Column(name = "places_reservees", nullable = false)
    private int placesReservees = 0;

    protected CategorieBillet() {
        // requis par JPA
    }

    public CategorieBillet(Evenement evenement) {
        this.evenement = evenement;
    }

    public int getPlacesRestantes() {
        return nbPlaces - placesReservees;
    }

    public Long getId() {
        return id;
    }

    public Evenement getEvenement() {
        return evenement;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public BigDecimal getTarif() {
        return tarif;
    }

    public void setTarif(BigDecimal tarif) {
        this.tarif = tarif;
    }

    public int getNbPlaces() {
        return nbPlaces;
    }

    public void setNbPlaces(int nbPlaces) {
        this.nbPlaces = nbPlaces;
    }

    public int getPlacesReservees() {
        return placesReservees;
    }
}
