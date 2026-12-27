package fr.uco.billetterie.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementDto;
import fr.uco.billetterie.dto.EvenementRequest;
import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.dto.ReservationRequest;
import fr.uco.billetterie.entity.Lieu;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.Utilisateur;
import fr.uco.billetterie.repository.LieuRepository;
import fr.uco.billetterie.repository.UtilisateurRepository;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ReservationService;

/**
 * Jeu de donnees insere au premier demarrage (base vide). Il passe par les
 * services : les compteurs de places et l'historique sont donc coherents.
 */
@Component
@ConditionalOnProperty(name = "billetterie.donnees-demo", havingValue = "true")
public class DonneesDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesDemo.class);
    private static final String OUEST = "orga.ouest@billetterie.fr";
    private static final String ANGERS = "orga.angers@billetterie.fr";
    private static final String ALICE = "alice@exemple.fr";
    private static final String BRUNO = "bruno@exemple.fr";
    private static final String CHLOE = "chloe@exemple.fr";

    private final UtilisateurRepository utilisateurRepository;
    private final LieuRepository lieuRepository;
    private final EvenementService evenementService;
    private final ReservationService reservationService;
    private final PasswordEncoder passwordEncoder;

    public DonneesDemo(UtilisateurRepository utilisateurRepository, LieuRepository lieuRepository,
            EvenementService evenementService, ReservationService reservationService,
            PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.lieuRepository = lieuRepository;
        this.evenementService = evenementService;
        this.reservationService = reservationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (utilisateurRepository.count() > 0) {
            return;
        }
        utilisateur("Administrateur", "admin@billetterie.fr", Role.ADMIN);
        utilisateur("Ouest Spectacles", OUEST, Role.ORGANISATEUR);
        utilisateur("Angers Événements", ANGERS, Role.ORGANISATEUR);
        utilisateur("Alice Martin", ALICE, Role.CLIENT);
        utilisateur("Bruno Le Gall", BRUNO, Role.CLIENT);
        utilisateur("Chloé Dubois", CHLOE, Role.CLIENT);

        Long arena = lieu("Grande Halle", "12 rue du Port", "Vannes", 2000);
        Long theatre = lieu("Théâtre des Remparts", "3 place du Marché", "Vannes", 400);
        Long salle = lieu("Salle du Lac", "45 avenue du Lac", "Angers", 800);
        Long club = lieu("Le Petit Club", "8 rue Basse", "Angers", 60);

        EvenementDto festival = evenement(OUEST, "Festival Électro de l'Ouest",
                "Une nuit de musique électronique avec six artistes sur deux scènes.", 45, 21, arena, 1500);
        Long festStandard = categorie(OUEST, festival, "Standard", "35.00", 1000);
        Long festVip = categorie(OUEST, festival, "VIP", "80.00", 100);
        Long festEtudiant = categorie(OUEST, festival, "Étudiant", "25.00", 400);

        EvenementDto piece = evenement(OUEST, "Le Malade imaginaire",
                "La comédie de Molière dans une mise en scène contemporaine.", 20, 20, theatre, 300);
        Long pieceStandard = categorie(OUEST, piece, "Standard", "22.00", 200);
        categorie(OUEST, piece, "Étudiant", "12.00", 100);

        EvenementDto salon = evenement(ANGERS, "Salon Data et IA",
                "Conférences, ateliers et rencontres avec les entreprises de la région.", 60, 9, salle, 600);
        Long salonStandard = categorie(ANGERS, salon, "Professionnel", "50.00", 300);
        Long salonEtudiant = categorie(ANGERS, salon, "Étudiant", "0.00", 300);

        // 5 places seulement : pratique pour montrer la gestion de la concurrence
        EvenementDto standup = evenement(ANGERS, "Soirée Stand-up",
                "Quatre humoristes, une petite salle et seulement cinq places.", 10, 20, club, 5);
        categorie(ANGERS, standup, "Standard", "15.00", 5);

        reserver(ALICE, festival, festStandard, 2);
        reserver(ALICE, piece, pieceStandard, 2);
        reserver(BRUNO, festival, festVip, 1);
        reserver(BRUNO, salon, salonStandard, 1);
        reserver(CHLOE, festival, festEtudiant, 3);
        ReservationDto aAnnuler = reserver(CHLOE, salon, salonEtudiant, 1);
        reservationService.annuler(aAnnuler.id(), CHLOE);

        log.info("Jeu de données de démonstration inséré (mot de passe de tous les comptes : password)");
    }

    private void utilisateur(String nom, String email, Role role) {
        utilisateurRepository.save(new Utilisateur(nom, email, passwordEncoder.encode("password"), role));
    }

    private Long lieu(String nom, String adresse, String ville, int capacite) {
        return lieuRepository.save(new Lieu(nom, adresse, ville, capacite)).getId();
    }

    private EvenementDto evenement(String organisateur, String nom, String description, int dansJours, int heure,
            Long lieuId, int capacite) {
        LocalDateTime date = LocalDateTime.now().plusDays(dansJours).withHour(heure).withMinute(0).withSecond(0)
                .withNano(0);
        return evenementService.creer(new EvenementRequest(nom, description, date, lieuId, capacite), organisateur);
    }

    private Long categorie(String organisateur, EvenementDto evenement, String nom, String tarif, int nbPlaces) {
        return evenementService.ajouterCategorie(evenement.id(),
                new CategorieRequest(nom, new BigDecimal(tarif), nbPlaces), organisateur).id();
    }

    private ReservationDto reserver(String client, EvenementDto evenement, Long categorieId, int quantite) {
        return reservationService.reserver(new ReservationRequest(evenement.id(),
                List.of(new ReservationRequest.Ligne(categorieId, quantite))), client);
    }
}
