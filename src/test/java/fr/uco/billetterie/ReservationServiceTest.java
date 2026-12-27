package fr.uco.billetterie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementDto;
import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.dto.ReservationRequest;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.StatutEvenement;
import fr.uco.billetterie.entity.StatutReservation;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ReservationService;

@SpringBootTest
@ActiveProfiles("test")
class ReservationServiceTest {

    @Autowired
    private JeuDeTest jeu;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private EvenementService evenementService;

    private String organisateur;
    private String client;
    private Long evenementId;
    private Long standard;
    private Long vip;

    @BeforeEach
    void preparer() {
        organisateur = jeu.utilisateur(Role.ORGANISATEUR);
        client = jeu.utilisateur(Role.CLIENT);
        evenementId = jeu.evenement(organisateur, 100);
        standard = jeu.categorie(organisateur, evenementId, "Standard", "20.00", 50);
        vip = jeu.categorie(organisateur, evenementId, "VIP", "60.00", 2);
    }

    @Test
    void reserverPlusieursCategories() {
        ReservationDto r = reservationService.reserver(new ReservationRequest(evenementId,
                List.of(new ReservationRequest.Ligne(standard, 2), new ReservationRequest.Ligne(vip, 1))), client);

        assertEquals(StatutReservation.CONFIRMEE, r.statut());
        assertEquals(3, r.billets().size());
        assertEquals(0, new BigDecimal("100.00").compareTo(r.montantTotal()));
        assertEquals(1, r.historique().size());
        assertEquals(97, evenementService.consulter(evenementId).placesRestantes());
        assertEquals(0, new BigDecimal("100.00")
                .compareTo(evenementService.ventes(evenementId, organisateur).chiffreAffaires()));
    }

    @Test
    void annulerLibereLesPlacesEtHistorise() {
        ReservationDto r = reservationService.reserver(JeuDeTest.demande(evenementId, vip, 2), client);
        ReservationDto annulee = reservationService.annuler(r.id(), client);

        assertEquals(StatutReservation.ANNULEE, annulee.statut());
        assertEquals(2, annulee.historique().size());
        assertEquals(100, evenementService.consulter(evenementId).placesRestantes());
        assertThrows(RegleMetierException.class, () -> reservationService.annuler(r.id(), client));
        assertEquals(100, evenementService.consulter(evenementId).placesRestantes());
    }

    @Test
    void uneCategorieCompleteAnnuleToutLaDemande() {
        ReservationRequest demande = new ReservationRequest(evenementId,
                List.of(new ReservationRequest.Ligne(standard, 2), new ReservationRequest.Ligne(vip, 3)));

        assertThrows(RegleMetierException.class, () -> reservationService.reserver(demande, client));
        assertEquals(100, evenementService.consulter(evenementId).placesRestantes());
    }

    @Test
    void refuserUneCategorieDUnAutreEvenement() {
        Long autre = jeu.evenement(organisateur, 10);
        assertThrows(RessourceIntrouvableException.class,
                () -> reservationService.reserver(JeuDeTest.demande(autre, standard, 1), client));
    }

    @Test
    void unClientNeVoitPasLesReservationsDesAutres() {
        ReservationDto r = reservationService.reserver(JeuDeTest.demande(evenementId, standard, 1), client);
        String curieux = jeu.utilisateur(Role.CLIENT);

        assertThrows(AccesInterditException.class, () -> reservationService.consulter(r.id(), curieux));
        assertThrows(AccesInterditException.class, () -> reservationService.annuler(r.id(), curieux));
    }

    @Test
    void lesCategoriesNeDepassentPasLaCapacite() {
        assertThrows(RegleMetierException.class, () -> evenementService.ajouterCategorie(evenementId,
                new CategorieRequest("Étudiant", BigDecimal.TEN, 49), organisateur));
    }

    @Test
    void supprimerUnEvenementReserveLAnnule() {
        ReservationDto r = reservationService.reserver(JeuDeTest.demande(evenementId, standard, 2), client);

        assertFalse(evenementService.supprimer(evenementId, organisateur));

        EvenementDto evenement = evenementService.consulter(evenementId);
        assertEquals(StatutEvenement.ANNULE, evenement.statut());
        assertEquals(100, evenement.placesRestantes());
        assertEquals(StatutReservation.ANNULEE, reservationService.consulter(r.id(), client).statut());
    }

    @Test
    void supprimerUnEvenementSansReservationLEfface() {
        assertTrue(evenementService.supprimer(evenementId, organisateur));
        assertThrows(RessourceIntrouvableException.class, () -> evenementService.consulter(evenementId));
    }
}
