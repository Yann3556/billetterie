package fr.uco.billetterie.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.ReservationService;

@Controller
@RequestMapping("/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public String liste(Principal principal, Model model) {
        model.addAttribute("reservations", reservationService.mesReservations(principal.getName()));
        return "reservations";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") Long id, Principal principal, Model model) {
        model.addAttribute("reservation", reservationService.consulter(id, principal.getName()));
        return "reservation";
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable("id") Long id, Principal principal, RedirectAttributes redirection) {
        try {
            reservationService.annuler(id, principal.getName());
            redirection.addFlashAttribute("succes", "La réservation est annulée, les places sont libérées.");
        } catch (RegleMetierException e) {
            redirection.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/reservations/" + id;
    }
}
