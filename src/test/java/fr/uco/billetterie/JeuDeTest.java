package fr.uco.billetterie;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementRequest;
import fr.uco.billetterie.dto.ReservationRequest;
import fr.uco.billetterie.entity.Lieu;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.Utilisateur;
import fr.uco.billetterie.repository.LieuRepository;
import fr.uco.billetterie.repository.UtilisateurRepository;
import fr.uco.billetterie.service.EvenementService;

/** Fabrique de donnees : chaque test cree les siennes, avec des emails uniques. */
@Component
public class JeuDeTest {

    private final UtilisateurRepository utilisateurs;
    private final LieuRepository lieux;
    private final EvenementService evenements;
    private final PasswordEncoder encoder;

    public JeuDeTest(UtilisateurRepository utilisateurs, LieuRepository lieux, EvenementService evenements,
            PasswordEncoder encoder) {
        this.utilisateurs = utilisateurs;
        this.lieux = lieux;
        this.evenements = evenements;
        this.encoder = encoder;
    }

    public String utilisateur(Role role) {
        String email = UUID.randomUUID() + "@test.fr";
        utilisateurs.save(new Utilisateur("Test", email, encoder.encode("password"), role));
        return email;
    }

    public Long lieu(int capacite) {
        return lieux.save(new Lieu("Salle", "1 rue du Test", "Angers", capacite)).getId();
    }

    public Long evenement(String organisateur, int capacite) {
        return evenements.creer(new EvenementRequest("Concert", "Description", LocalDateTime.now().plusDays(10),
                lieu(1000), capacite), organisateur).id();
    }

    public Long categorie(String organisateur, Long evenementId, String nom, String tarif, int places) {
        return evenements.ajouterCategorie(evenementId, new CategorieRequest(nom, new BigDecimal(tarif), places),
                organisateur).id();
    }

    public static ReservationRequest demande(Long evenementId, Long categorieId, int quantite) {
        return new ReservationRequest(evenementId, List.of(new ReservationRequest.Ligne(categorieId, quantite)));
    }
}
