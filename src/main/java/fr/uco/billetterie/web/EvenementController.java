package fr.uco.billetterie.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ReservationService;

@Controller
public class EvenementController {

    private final EvenementService evenementService;
    private final ReservationService reservationService;

    public EvenementController(EvenementService evenementService, ReservationService reservationService) {
        this.evenementService = evenementService;
        this.reservationService = reservationService;
    }

    @GetMapping("/")
    public String liste(@RequestParam(name = "recherche", required = false) String recherche, Model model) {
        model.addAttribute("evenements", evenementService.rechercher(recherche));
        model.addAttribute("recherche", recherche);
        return "evenements";
    }

    @GetMapping("/evenements/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        model.addAttribute("evenement", evenementService.consulter(id));
        model.addAttribute("maxBillets", ReservationService.MAX_BILLETS);
        return "evenement";
    }

    @PostMapping("/evenements/{id}/reserver")
    public String reserver(@PathVariable("id") Long id, @ModelAttribute("form") ReservationForm form,
            Principal principal, RedirectAttributes redirection) {
        try {
            ReservationDto reservation = reservationService.reserver(form.versDemande(id), principal.getName());
            redirection.addFlashAttribute("succes", "Votre réservation est confirmée.");
            return "redirect:/reservations/" + reservation.id();
        } catch (RegleMetierException e) {
            redirection.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/evenements/" + id;
        }
    }
}
