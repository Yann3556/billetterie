package fr.uco.billetterie.api;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.uco.billetterie.dto.CategorieDto;
import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementDto;
import fr.uco.billetterie.dto.EvenementRequest;
import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.dto.VentesDto;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/evenements")
@Tag(name = "Événements", description = "Consultation publique et gestion par les organisateurs")
public class EvenementApiController {

    private final EvenementService evenementService;
    private final ReservationService reservationService;

    public EvenementApiController(EvenementService evenementService, ReservationService reservationService) {
        this.evenementService = evenementService;
        this.reservationService = reservationService;
    }

    @GetMapping
    @Operation(summary = "Lister ou rechercher les événements à venir (public)")
    public List<EvenementDto> rechercher(@RequestParam(name = "recherche", required = false) String recherche) {
        return evenementService.rechercher(recherche);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un événement (public)")
    public EvenementDto consulter(@PathVariable("id") Long id) {
        return evenementService.consulter(id);
    }

    @GetMapping("/{id}/categories")
    @Operation(summary = "Consulter les catégories de billets et leurs disponibilités (public)")
    public List<CategorieDto> categories(@PathVariable("id") Long id) {
        return evenementService.consulter(id).categories();
    }

    @GetMapping("/geres")
    @Operation(summary = "Lister mes événements (organisateur)")
    public List<EvenementDto> geres(Principal principal) {
        return evenementService.listerGeres(principal.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un événement (organisateur)")
    public EvenementDto creer(@Valid @RequestBody EvenementRequest demande, Principal principal) {
        return evenementService.creer(demande, principal.getName());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un événement (organisateur)")
    public EvenementDto modifier(@PathVariable("id") Long id, @Valid @RequestBody EvenementRequest demande,
            Principal principal) {
        return evenementService.modifier(id, demande, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un événement (organisateur)",
            description = "S'il a des réservations, il est annulé et ses réservations aussi, pour garder l'historique.")
    public void supprimer(@PathVariable("id") Long id, Principal principal) {
        evenementService.supprimer(id, principal.getName());
    }

    @PostMapping("/{id}/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une catégorie de billets (organisateur)")
    public CategorieDto ajouterCategorie(@PathVariable("id") Long id, @Valid @RequestBody CategorieRequest demande,
            Principal principal) {
        return evenementService.ajouterCategorie(id, demande, principal.getName());
    }

    @PutMapping("/{id}/categories/{categorieId}")
    @Operation(summary = "Modifier une catégorie (organisateur)")
    public CategorieDto modifierCategorie(@PathVariable("id") Long id, @PathVariable("categorieId") Long categorieId,
            @Valid @RequestBody CategorieRequest demande, Principal principal) {
        return evenementService.modifierCategorie(id, categorieId, demande, principal.getName());
    }

    @DeleteMapping("/{id}/categories/{categorieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une catégorie sans billet (organisateur)")
    public void supprimerCategorie(@PathVariable("id") Long id, @PathVariable("categorieId") Long categorieId,
            Principal principal) {
        evenementService.supprimerCategorie(id, categorieId, principal.getName());
    }

    @GetMapping("/{id}/reservations")
    @Operation(summary = "Consulter les réservations d'un événement (organisateur)")
    public List<ReservationDto> reservations(@PathVariable("id") Long id, Principal principal) {
        return reservationService.listerParEvenement(id, principal.getName());
    }

    @GetMapping("/{id}/ventes")
    @Operation(summary = "Consulter les ventes d'un événement (organisateur)")
    public VentesDto ventes(@PathVariable("id") Long id, Principal principal) {
        return evenementService.ventes(id, principal.getName());
    }
}
