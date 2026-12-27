package fr.uco.billetterie.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uco.billetterie.dto.CategorieDto;
import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementDto;
import fr.uco.billetterie.dto.EvenementRequest;
import fr.uco.billetterie.dto.VentesDto;
import fr.uco.billetterie.entity.CategorieBillet;
import fr.uco.billetterie.entity.Evenement;
import fr.uco.billetterie.entity.Lieu;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.StatutEvenement;
import fr.uco.billetterie.entity.StatutReservation;
import fr.uco.billetterie.entity.Utilisateur;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.repository.BilletRepository;
import fr.uco.billetterie.repository.CategorieBilletRepository;
import fr.uco.billetterie.repository.EvenementRepository;
import fr.uco.billetterie.repository.LieuRepository;
import fr.uco.billetterie.repository.ReservationRepository;

@Service
public class EvenementService {

    private final EvenementRepository evenementRepository;
    private final CategorieBilletRepository categorieRepository;
    private final LieuRepository lieuRepository;
    private final ReservationRepository reservationRepository;
    private final BilletRepository billetRepository;
    private final UtilisateurService utilisateurService;
    private final ReservationService reservationService;

    public EvenementService(EvenementRepository evenementRepository, CategorieBilletRepository categorieRepository,
            LieuRepository lieuRepository, ReservationRepository reservationRepository,
            BilletRepository billetRepository, UtilisateurService utilisateurService,
            ReservationService reservationService) {
        this.evenementRepository = evenementRepository;
        this.categorieRepository = categorieRepository;
        this.lieuRepository = lieuRepository;
        this.reservationRepository = reservationRepository;
        this.billetRepository = billetRepository;
        this.utilisateurService = utilisateurService;
        this.reservationService = reservationService;
    }

    // ---------------------------------------------------------------- consultation

    /** Evenements publies et a venir ; la recherche porte sur le nom, la description, le lieu et la ville. */
    @Transactional(readOnly = true)
    public List<EvenementDto> rechercher(String recherche) {
        String texte = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        return evenementRepository
                .rechercher(StatutEvenement.PUBLIE, LocalDateTime.now(), "%" + texte + "%")
                .stream().map(EvenementDto::de).toList();
    }

    @Transactional(readOnly = true)
    public EvenementDto consulter(Long id) {
        return EvenementDto.de(charger(id));
    }

    /** Les evenements de l'organisateur connecte (tous pour l'administrateur). */
    @Transactional(readOnly = true)
    public List<EvenementDto> listerGeres(String email) {
        Utilisateur u = utilisateurService.charger(email);
        List<Evenement> evenements = u.getRole() == Role.ADMIN
                ? evenementRepository.trouverTous()
                : evenementRepository.trouverParOrganisateur(email);
        return evenements.stream().map(EvenementDto::de).toList();
    }

    /** Comme consulter, mais reserve au gestionnaire de l'evenement. */
    @Transactional(readOnly = true)
    public EvenementDto consulterGere(Long id, String email) {
        Evenement evenement = charger(id);
        utilisateurService.verifierGestionnaire(evenement, email);
        return EvenementDto.de(evenement);
    }

    @Transactional(readOnly = true)
    public VentesDto ventes(Long id, String email) {
        Evenement evenement = charger(id);
        utilisateurService.verifierGestionnaire(evenement, email);

        Map<Long, BigDecimal> montants = new HashMap<>();
        for (Object[] ligne : billetRepository.chiffreAffairesParCategorie(id, StatutReservation.CONFIRMEE)) {
            montants.put((Long) ligne[0], (BigDecimal) ligne[1]);
        }

        List<VentesDto.LigneVente> lignes = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CategorieBillet c : evenement.getCategories()) {
            BigDecimal montant = montants.getOrDefault(c.getId(), BigDecimal.ZERO);
            total = total.add(montant);
            lignes.add(new VentesDto.LigneVente(c.getId(), c.getNom(), c.getTarif(), c.getNbPlaces(),
                    c.getPlacesReservees(), c.getPlacesRestantes(), montant));
        }
        int taux = BigDecimal.valueOf(evenement.getPlacesReservees() * 100L)
                .divide(BigDecimal.valueOf(evenement.getCapaciteMax()), 0, RoundingMode.HALF_UP).intValue();
        return new VentesDto(id, evenement.getNom(), evenement.getCapaciteMax(), evenement.getPlacesReservees(),
                taux, total, lignes);
    }

    // ---------------------------------------------------------------- evenements

    @Transactional
    public EvenementDto creer(EvenementRequest demande, String email) {
        Utilisateur organisateur = utilisateurService.charger(email);
        if (organisateur.getRole() == Role.CLIENT) {
            throw new AccesInterditException("Seul un organisateur peut créer un événement");
        }
        Evenement evenement = new Evenement(organisateur);
        appliquer(demande, evenement);
        return EvenementDto.de(evenementRepository.save(evenement));
    }

    @Transactional
    public EvenementDto modifier(Long id, EvenementRequest demande, String email) {
        Evenement evenement = verrouillerPourModification(id, email);
        if (demande.getCapaciteMax() < totalPlacesCategories(evenement)) {
            throw new RegleMetierException("La capacité ne peut pas être inférieure au total des places des catégories ("
                    + totalPlacesCategories(evenement) + ")");
        }
        appliquer(demande, evenement);
        return EvenementDto.de(evenement);
    }

    /**
     * Sans reservation, l'evenement est efface. Sinon on garde la trace : ses
     * reservations sont annulees (et historisees) et il passe au statut ANNULE.
     *
     * @return true si l'evenement a ete efface, false s'il a ete annule
     */
    @Transactional
    public boolean supprimer(Long id, String email) {
        Evenement evenement = verrouillerPourModification(id, email);
        if (!reservationRepository.existsByEvenementId(id)) {
            evenementRepository.delete(evenement);
            return true;
        }
        if (!evenement.getDateEvenement().isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("Un événement passé avec des réservations ne peut plus être supprimé");
        }
        for (Long reservationId : reservationRepository.trouverIds(id, StatutReservation.CONFIRMEE)) {
            reservationService.annulerSansControle(reservationId, email, "Événement annulé par l'organisateur");
        }
        // on recharge : les requetes UPDATE ci-dessus ont vide le contexte de persistance
        charger(id).setStatut(StatutEvenement.ANNULE);
        return false;
    }

    private void appliquer(EvenementRequest demande, Evenement evenement) {
        Lieu lieu = lieuRepository.findById(demande.getLieuId())
                .orElseThrow(() -> new RessourceIntrouvableException("Lieu introuvable : " + demande.getLieuId()));
        if (demande.getCapaciteMax() > lieu.getCapacite()) {
            throw new RegleMetierException("Le lieu « " + lieu.getNom() + " » accueille au maximum "
                    + lieu.getCapacite() + " personnes");
        }
        evenement.setNom(demande.getNom().trim());
        evenement.setDescription(demande.getDescription().trim());
        evenement.setDateEvenement(demande.getDate());
        evenement.setLieu(lieu);
        evenement.setCapaciteMax(demande.getCapaciteMax());
    }

    // ---------------------------------------------------------------- categories

    @Transactional
    public CategorieDto ajouterCategorie(Long evenementId, CategorieRequest demande, String email) {
        Evenement evenement = verrouillerPourModification(evenementId, email);
        verifierCategorie(evenement, demande, null);
        CategorieBillet categorie = new CategorieBillet(evenement);
        appliquer(demande, categorie);
        return CategorieDto.de(categorieRepository.save(categorie));
    }

    @Transactional
    public CategorieDto modifierCategorie(Long evenementId, Long categorieId, CategorieRequest demande, String email) {
        Evenement evenement = verrouillerPourModification(evenementId, email);
        CategorieBillet categorie = trouverCategorie(evenement, categorieId);
        if (demande.getNbPlaces() < categorie.getPlacesReservees()) {
            throw new RegleMetierException("Impossible de descendre sous les " + categorie.getPlacesReservees()
                    + " places déjà réservées");
        }
        verifierCategorie(evenement, demande, categorieId);
        appliquer(demande, categorie);
        return CategorieDto.de(categorie);
    }

    @Transactional
    public void supprimerCategorie(Long evenementId, Long categorieId, String email) {
        Evenement evenement = verrouillerPourModification(evenementId, email);
        CategorieBillet categorie = trouverCategorie(evenement, categorieId);
        if (billetRepository.existsByCategorieId(categorieId)) {
            throw new RegleMetierException("Des billets existent pour cette catégorie : elle ne peut pas être supprimée");
        }
        evenement.getCategories().remove(categorie);
    }

    private void appliquer(CategorieRequest demande, CategorieBillet categorie) {
        categorie.setNom(demande.getNom().trim());
        categorie.setTarif(demande.getTarif());
        categorie.setNbPlaces(demande.getNbPlaces());
    }

    /** Nom unique dans l'evenement, et total des categories limite a la capacite de l'evenement. */
    private void verifierCategorie(Evenement evenement, CategorieRequest demande, Long idIgnore) {
        int total = demande.getNbPlaces();
        for (CategorieBillet c : evenement.getCategories()) {
            if (c.getId().equals(idIgnore)) {
                continue;
            }
            if (c.getNom().equalsIgnoreCase(demande.getNom().trim())) {
                throw new RegleMetierException("La catégorie « " + c.getNom() + " » existe déjà");
            }
            total += c.getNbPlaces();
        }
        if (total > evenement.getCapaciteMax()) {
            throw new RegleMetierException("Le total des catégories (" + total + ") dépasse la capacité de l'événement ("
                    + evenement.getCapaciteMax() + ")");
        }
    }

    private CategorieBillet trouverCategorie(Evenement evenement, Long categorieId) {
        return evenement.getCategories().stream().filter(c -> c.getId().equals(categorieId)).findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException("Catégorie introuvable : " + categorieId));
    }

    private int totalPlacesCategories(Evenement evenement) {
        return evenement.getCategories().stream().mapToInt(CategorieBillet::getNbPlaces).sum();
    }

    // ---------------------------------------------------------------- outils

    private Evenement charger(Long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Événement introuvable : " + id));
    }

    private Evenement verrouillerPourModification(Long id, String email) {
        Evenement evenement = evenementRepository.verrouiller(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Événement introuvable : " + id));
        utilisateurService.verifierGestionnaire(evenement, email);
        if (evenement.getStatut() == StatutEvenement.ANNULE) {
            throw new RegleMetierException("Cet événement est annulé, il ne peut plus être modifié");
        }
        return evenement;
    }
}
