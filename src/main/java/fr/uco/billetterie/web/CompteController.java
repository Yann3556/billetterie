package fr.uco.billetterie.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uco.billetterie.dto.InscriptionRequest;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.UtilisateurService;
import jakarta.validation.Valid;

@Controller
public class CompteController {

    private final UtilisateurService utilisateurService;

    public CompteController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    /** Le POST /connexion est traite par Spring Security. */
    @GetMapping("/connexion")
    public String connexion() {
        return "connexion";
    }

    @GetMapping("/inscription")
    public String formulaire(Model model) {
        model.addAttribute("form", new InscriptionRequest());
        return "inscription";
    }

    @PostMapping("/inscription")
    public String inscrire(@Valid @ModelAttribute("form") InscriptionRequest form, BindingResult erreurs,
            RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return "inscription";
        }
        try {
            utilisateurService.inscrire(form);
        } catch (RegleMetierException e) {
            erreurs.rejectValue("email", "existe", e.getMessage());
            return "inscription";
        }
        redirection.addFlashAttribute("succes", "Compte créé, vous pouvez vous connecter.");
        return "redirect:/connexion";
    }
}
