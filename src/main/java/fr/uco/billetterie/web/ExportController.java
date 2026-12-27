package fr.uco.billetterie.web;

import java.security.Principal;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uco.billetterie.dto.ExportFiltre;
import fr.uco.billetterie.dto.ExportResultat;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ExportService;

@Controller
@RequestMapping("/organisateur/exports")
public class ExportController {

    private final ExportService exportService;
    private final EvenementService evenementService;

    public ExportController(ExportService exportService, EvenementService evenementService) {
        this.exportService = exportService;
        this.evenementService = evenementService;
    }

    @GetMapping
    public String page(Principal principal, Model model) {
        model.addAttribute("evenements", evenementService.listerGeres(principal.getName()));
        model.addAttribute("fichiers", exportService.listerFichiers(principal.getName()));
        return "organisateur/exports";
    }

    @PostMapping
    public String lancer(@ModelAttribute("filtre") ExportFiltre filtre, Principal principal,
            RedirectAttributes redirection) {
        try {
            ExportResultat resultat = exportService.exporter(filtre, principal.getName());
            if ("COMPLETED".equals(resultat.statut())) {
                redirection.addFlashAttribute("succes",
                        "Export terminé : " + resultat.nbReservations() + " réservation(s) exportée(s).");
            } else {
                redirection.addFlashAttribute("erreur", "L'export a échoué, consultez les journaux de l'application.");
            }
        } catch (RegleMetierException e) {
            redirection.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/organisateur/exports";
    }

    @GetMapping("/{fichier}")
    public ResponseEntity<Resource> telecharger(@PathVariable("fichier") String fichier, Principal principal) {
        Resource contenu = new FileSystemResource(exportService.trouverFichier(fichier, principal.getName()).toFile());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fichier + "\"")
                .body(contenu);
    }
}
