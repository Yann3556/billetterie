package fr.uco.billetterie.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_reservation", nullable = false)
    private LocalDateTime dateReservation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReservation statut;

    @Column(name = "montant_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Utilisateur client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evenement_id", nullable = false)
    private Evenement evenement;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<Billet> billets = new ArrayList<>();

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<HistoriqueStatut> historique = new ArrayList<>();

    protected Reservation() {
        // requis par JPA
    }

    public Reservation(Utilisateur client, Evenement evenement, LocalDateTime dateReservation) {
        this.client = client;
        this.evenement = evenement;
        this.dateReservation = dateReservation;
        this.statut = StatutReservation.CONFIRMEE;
    }

    /** Ajoute un billet au tarif actuel de la categorie et met a jour le montant. */
    public void ajouterBillet(CategorieBillet categorie) {
        Billet billet = new Billet(this, categorie, categorie.getTarif());
        billets.add(billet);
        montantTotal = montantTotal.add(billet.getPrix());
    }

    public void ajouterHistorique(HistoriqueStatut ligne) {
        historique.add(ligne);
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getDateReservation() {
        return dateReservation;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public Utilisateur getClient() {
        return client;
    }

    public Evenement getEvenement() {
        return evenement;
    }

    public List<Billet> getBillets() {
        return billets;
    }

    public List<HistoriqueStatut> getHistorique() {
        return historique;
    }
}
