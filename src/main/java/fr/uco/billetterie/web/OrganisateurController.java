package fr.uco.billetterie.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uco.billetterie.dto.CategorieRequest;
import fr.uco.billetterie.dto.EvenementDto;
import fr.uco.billetterie.dto.EvenementRequest;
import fr.uco.billetterie.dto.LieuRequest;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.LieuService;
import fr.uco.billetterie.service.ReservationService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organisateur")
public class OrganisateurController {

    private final EvenementService evenementService;
    private final ReservationService reservationService;
    private final LieuService lieuService;

    public OrganisateurController(EvenementService evenementService, ReservationService reservationService,
            LieuService lieuService) {
        this.evenementService = evenementService;
        this.reservationService = reservationService;
        this.lieuService = lieuService;
    }

    @GetMapping
    public String tableauDeBord(Principal principal, Model model) {
        model.addAttribute("evenements", evenementService.listerGeres(principal.getName()));
        return "organisateur/tableau";
    }

    @GetMapping("/evenements/{id}")
    public String detail(@PathVariable("id") Long id, Principal principal, Model model) {
        String email = principal.getName();
        model.addAttribute("evenement", evenementService.consulterGere(id, email));
        model.addAttribute("ventes", evenementService.ventes(id, email));
        model.addAttribute("reservations", reservationService.listerParEvenement(id, email));
        return "organisateur/evenement";
    }

    // ---------------------------------------------------------------- evenement

    @GetMapping("/evenements/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new EvenementRequest());
        return formulaire(model, null);
    }

    @PostMapping("/evenements/nouveau")
    public String creer(@Valid @ModelAttribute("form") EvenementRequest form, BindingResult erreurs, Model model,
            Principal principal, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return formulaire(model, null);
        }
        try {
            EvenementDto cree = evenementService.creer(form, principal.getName());
            redirection.addFlashAttribute("succes", "Événement créé. Ajoutez maintenant ses catégories de billets.");
            return "redirect:/organisateur/evenements/" + cree.id();
        } catch (RegleMetierException e) {
            erreurs.reject("regle", e.getMessage());
            return formulaire(model, null);
        }
    }

    @GetMapping("/evenements/{id}/modifier")
    public String modifier(@PathVariable("id") Long id, Principal principal, Model model) {
        EvenementDto e = evenementService.consulterGere(id, principal.getName());
        model.addAttribute("form",
                new EvenementRequest(e.nom(), e.description(), e.date(), e.lieu().id(), e.capaciteMax()));
        return formulaire(model, id);
    }

    @PostMapping("/evenements/{id}/modifier")
    public String enregistrer(@PathVariable("id") Long id, @Valid @ModelAttribute("form") EvenementRequest form,
            BindingResult erreurs, Model model, Principal principal, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return formulaire(model, id);
        }
        try {
            evenementService.modifier(id, form, principal.getName());
        } catch (RegleMetierException e) {
            erreurs.reject("regle", e.getMessage());
            return formulaire(model, id);
        }
        redirection.addFlashAttribute("succes", "Événement modifié.");
        return "redirect:/organisateur/evenements/" + id;
    }

    @PostMapping("/evenements/{id}/supprimer")
    public String supprimer(@PathVariable("id") Long id, Principal principal, RedirectAttributes redirection) {
        try {
            boolean efface = evenementService.supprimer(id, principal.getName());
            redirection.addFlashAttribute("succes", efface ? "Événement supprimé."
                    : "Événement annulé, ainsi que toutes ses réservations.");
            return "redirect:/organisateur";
        } catch (RegleMetierException e) {
            redirection.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/organisateur/evenements/" + id;
        }
    }

    private String formulaire(Model model, Long id) {
        model.addAttribute("lieux", lieuService.lister());
        model.addAttribute("evenementId", id);
        return "organisateur/evenement-form";
    }

    // ---------------------------------------------------------------- categories

    @PostMapping("/evenements/{id}/categories")
    public String ajouterCategorie(@PathVariable("id") Long id, @Valid @ModelAttribute("categorie") CategorieRequest form,
            BindingResult erreurs, Principal principal, RedirectAttributes redirection) {
        return actionCategorie(id, erreurs, redirection, "Catégorie ajoutée.",
                () -> evenementService.ajouterCategorie(id, form, principal.getName()));
    }

    @PostMapping("/evenements/{id}/categories/{categorieId}")
    public String modifierCategorie(@PathVariable("id") Long id, @PathVariable("categorieId") Long categorieId,
            @Valid @ModelAttribute("categorie") CategorieRequest form, BindingResult erreurs, Principal principal,
            RedirectAttributes redirection) {
        return actionCategorie(id, erreurs, redirection, "Catégorie modifiée.",
                () -> evenementService.modifierCategorie(id, categorieId, form, principal.getName()));
    }

    @PostMapping("/evenements/{id}/categories/{categorieId}/supprimer")
    public String supprimerCategorie(@PathVariable("id") Long id, @PathVariable("categorieId") Long categorieId,
            Principal principal, RedirectAttributes redirection) {
        return actionCategorie(id, null, redirection, "Catégorie supprimée.",
                () -> evenementService.supprimerCategorie(id, categorieId, principal.getName()));
    }

    private String actionCategorie(Long id, BindingResult erreurs, RedirectAttributes redirection, String succes,
            Runnable action) {
        if (erreurs != null && erreurs.hasErrors()) {
            boolean saisieIllisible = erreurs.getFieldErrors().stream().anyMatch(e -> e.isBindingFailure());
            redirection.addFlashAttribute("erreur",
                    saisieIllisible ? "Valeur numérique invalide" : erreurs.getFieldErrors().get(0).getDefaultMessage());
        } else {
            try {
                action.run();
                redirection.addFlashAttribute("succes", succes);
            } catch (RegleMetierException e) {
                redirection.addFlashAttribute("erreur", e.getMessage());
            }
        }
        return "redirect:/organisateur/evenements/" + id;
    }

    // ---------------------------------------------------------------- lieux

    @GetMapping("/lieux/nouveau")
    public String nouveauLieu(Model model) {
        model.addAttribute("form", new LieuRequest());
        return "organisateur/lieu-form";
    }

    @PostMapping("/lieux/nouveau")
    public String creerLieu(@Valid @ModelAttribute("form") LieuRequest form, BindingResult erreurs,
            RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return "organisateur/lieu-form";
        }
        lieuService.creer(form);
        redirection.addFlashAttribute("succes", "Lieu ajouté.");
        return "redirect:/organisateur/evenements/nouveau";
    }
}
