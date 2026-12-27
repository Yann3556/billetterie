package fr.uco.billetterie.web;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.ModelAndView;

import fr.uco.billetterie.dto.UtilisateurDto;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.service.UtilisateurService;

/** Elements communs a toutes les pages : utilisateur connecte et page d'erreur. */
@ControllerAdvice(basePackages = "fr.uco.billetterie.web")
public class WebErreurs {

    private final UtilisateurService utilisateurService;

    public WebErreurs(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    @ModelAttribute("moi")
    public UtilisateurDto utilisateurConnecte(Principal principal) {
        return principal == null ? null : utilisateurService.consulter(principal.getName());
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ModelAndView introuvable(RessourceIntrouvableException e, Principal principal) {
        return page(HttpStatus.NOT_FOUND, e.getMessage(), principal);
    }

    @ExceptionHandler(AccesInterditException.class)
    public ModelAndView interdit(AccesInterditException e, Principal principal) {
        return page(HttpStatus.FORBIDDEN, e.getMessage(), principal);
    }

    @ExceptionHandler(RegleMetierException.class)
    public ModelAndView regleMetier(RegleMetierException e, Principal principal) {
        return page(HttpStatus.CONFLICT, e.getMessage(), principal);
    }

    private ModelAndView page(HttpStatus statut, String detail, Principal principal) {
        ModelAndView page = new ModelAndView("error", statut);
        page.addObject("status", statut.value());
        page.addObject("detail", detail);
        if (principal != null) {
            page.addObject("moi", utilisateurService.consulter(principal.getName()));
        }
        return page;
    }
}
