package fr.uco.billetterie.api;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.dto.ReservationRequest;
import fr.uco.billetterie.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Réservations de l'utilisateur connecté")
public class ReservationApiController {

    private final ReservationService reservationService;

    public ReservationApiController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Réserver un ou plusieurs billets", description = "409 s'il ne reste pas assez de places.")
    public ReservationDto reserver(@Valid @RequestBody ReservationRequest demande, Principal principal) {
        return reservationService.reserver(demande, principal.getName());
    }

    @GetMapping
    @Operation(summary = "Lister mes réservations")
    public List<ReservationDto> mesReservations(Principal principal) {
        return reservationService.mesReservations(principal.getName());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation, ses billets et son historique")
    public ReservationDto consulter(@PathVariable("id") Long id, Principal principal) {
        return reservationService.consulter(id, principal.getName());
    }

    @PostMapping("/{id}/annulation")
    @Operation(summary = "Annuler une réservation", description = "Les places redeviennent disponibles.")
    public ReservationDto annuler(@PathVariable("id") Long id, Principal principal) {
        return reservationService.annuler(id, principal.getName());
    }
}
