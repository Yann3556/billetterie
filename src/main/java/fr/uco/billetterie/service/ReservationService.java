package fr.uco.billetterie.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.dto.ReservationRequest;
import fr.uco.billetterie.entity.Billet;
import fr.uco.billetterie.entity.CategorieBillet;
import fr.uco.billetterie.entity.Evenement;
import fr.uco.billetterie.entity.HistoriqueStatut;
import fr.uco.billetterie.entity.Reservation;
import fr.uco.billetterie.entity.StatutEvenement;
import fr.uco.billetterie.entity.StatutReservation;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.repository.CategorieBilletRepository;
import fr.uco.billetterie.repository.EvenementRepository;
import fr.uco.billetterie.repository.ReservationRepository;

/**
 * Toutes les operations verrouillent les lignes dans le meme ordre (evenement,
 * puis categories par id croissant), ce qui evite les interblocages.
 */
@Service
public class ReservationService {

    public static final int MAX_BILLETS = 10;

    private final ReservationRepository reservationRepository;
    private final EvenementRepository evenementRepository;
    private final CategorieBilletRepository categorieRepository;
    private final UtilisateurService utilisateurService;

    public ReservationService(ReservationRepository reservationRepository, EvenementRepository evenementRepository,
            CategorieBilletRepository categorieRepository, UtilisateurService utilisateurService) {
        this.reservationRepository = reservationRepository;
        this.evenementRepository = evenementRepository;
        this.categorieRepository = categorieRepository;
        this.utilisateurService = utilisateurService;
    }

    /** Tout ou rien : si une seule categorie manque de places, la transaction est annulee. */
    @Transactional
    public ReservationDto reserver(ReservationRequest demande, String email) {
        Map<Long, Integer> quantites = regrouperParCategorie(demande);
        int total = quantites.values().stream().mapToInt(Integer::intValue).sum();
        if (total > MAX_BILLETS) {
            throw new RegleMetierException("Maximum " + MAX_BILLETS + " billets par réservation");
        }

        Long evenementId = demande.evenementId();
        verifierReservable(evenementId);
        verifierCategories(evenementId, quantites);

        // 1. On prend les places (UPDATE conditionnels, sans risque de surreservation)
        if (evenementRepository.prendrePlaces(evenementId, total, StatutEvenement.PUBLIE) == 0) {
            throw new RegleMetierException("Il ne reste pas assez de places pour cet événement");
        }
        for (Map.Entry<Long, Integer> ligne : quantites.entrySet()) {
            if (categorieRepository.prendrePlaces(ligne.getKey(), ligne.getValue()) == 0) {
                throw new RegleMetierException("Il ne reste pas assez de places dans l'une des catégories choisies");
            }
        }

        // 2. On enregistre la reservation, ses billets et la premiere ligne d'historique
        Reservation reservation = new Reservation(utilisateurService.charger(email), chargerEvenement(evenementId),
                LocalDateTime.now());
        for (Map.Entry<Long, Integer> ligne : quantites.entrySet()) {
            CategorieBillet categorie = categorieRepository.findById(ligne.getKey()).orElseThrow();
            for (int i = 0; i < ligne.getValue(); i++) {
                reservation.ajouterBillet(categorie);
            }
        }
        reservation.ajouterHistorique(new HistoriqueStatut(reservation, null, StatutReservation.CONFIRMEE, email,
                "Création de la réservation"));
        return ReservationDto.de(reservationRepository.save(reservation));
    }

    /** Possible pour le client de la reservation et pour le gestionnaire de l'evenement. */
    @Transactional
    public ReservationDto annuler(Long id, String email) {
        Reservation reservation = charger(id);
        verifierAcces(reservation, email);
        if (!reservation.getEvenement().getDateEvenement().isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("L'événement est passé, la réservation ne peut plus être annulée");
        }
        boolean parLeClient = reservation.getClient().getEmail().equals(email);
        annulerSansControle(id, email, parLeClient ? "Annulation par le client" : "Annulation par l'organisateur");
        return ReservationDto.de(charger(id));
    }

    /** Annulation sans controle des droits : l'appelant les a deja verifies. */
    @Transactional
    public void annulerSansControle(Long id, String auteur, String motif) {
        Reservation reservation = charger(id);
        Long evenementId = reservation.getEvenement().getId();
        Map<Long, Integer> quantites = new TreeMap<>();
        for (Billet billet : reservation.getBillets()) {
            quantites.merge(billet.getCategorie().getId(), 1, Integer::sum);
        }
        int total = reservation.getBillets().size();

        evenementRepository.verrouiller(evenementId);
        if (reservationRepository.changerStatut(id, StatutReservation.CONFIRMEE, StatutReservation.ANNULEE) == 0) {
            throw new RegleMetierException("Cette réservation est déjà annulée");
        }
        evenementRepository.libererPlaces(evenementId, total);
        quantites.forEach(categorieRepository::libererPlaces);

        Reservation annulee = charger(id);
        annulee.ajouterHistorique(new HistoriqueStatut(annulee, StatutReservation.CONFIRMEE,
                StatutReservation.ANNULEE, auteur, motif));
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> mesReservations(String email) {
        return reservationRepository.trouverParClient(email).stream().map(ReservationDto::de).toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto consulter(Long id, String email) {
        Reservation reservation = charger(id);
        verifierAcces(reservation, email);
        return ReservationDto.de(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> listerParEvenement(Long evenementId, String email) {
        utilisateurService.verifierGestionnaire(chargerEvenement(evenementId), email);
        return reservationRepository.trouverParEvenement(evenementId).stream().map(ReservationDto::de).toList();
    }

    // ---------------------------------------------------------------- controles

    /** TreeMap : les categories sont traitees par id croissant. */
    private Map<Long, Integer> regrouperParCategorie(ReservationRequest demande) {
        Map<Long, Integer> quantites = new TreeMap<>();
        for (ReservationRequest.Ligne ligne : demande.lignes()) {
            if (ligne.quantite() < 1 || ligne.quantite() > MAX_BILLETS) {
                throw new RegleMetierException("La quantité doit être comprise entre 1 et " + MAX_BILLETS);
            }
            quantites.merge(ligne.categorieId(), ligne.quantite(), Integer::sum);
        }
        if (quantites.isEmpty()) {
            throw new RegleMetierException("Choisissez au moins un billet");
        }
        return quantites;
    }

    private void verifierReservable(Long evenementId) {
        Evenement evenement = chargerEvenement(evenementId);
        if (evenement.getStatut() != StatutEvenement.PUBLIE) {
            throw new RegleMetierException("Cet événement est annulé");
        }
        if (!evenement.getDateEvenement().isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("Cet événement est déjà passé");
        }
    }

    private void verifierCategories(Long evenementId, Map<Long, Integer> quantites) {
        List<Long> idsValides = categorieRepository.findByEvenementId(evenementId).stream()
                .map(CategorieBillet::getId).toList();
        if (!idsValides.containsAll(quantites.keySet())) {
            throw new RessourceIntrouvableException("Une catégorie demandée n'existe pas pour cet événement");
        }
    }

    private void verifierAcces(Reservation reservation, String email) {
        boolean estLeClient = reservation.getClient().getEmail().equals(email);
        if (!estLeClient && !utilisateurService.estGestionnaire(reservation.getEvenement(), email)) {
            throw new AccesInterditException("Cette réservation ne vous appartient pas");
        }
    }

    private Reservation charger(Long id) {
        return reservationRepository.trouverDetail(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Réservation introuvable : " + id));
    }

    private Evenement chargerEvenement(Long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Événement introuvable : " + id));
    }
}
