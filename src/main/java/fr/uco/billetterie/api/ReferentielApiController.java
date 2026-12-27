package fr.uco.billetterie.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.uco.billetterie.dto.InscriptionRequest;
import fr.uco.billetterie.dto.LieuDto;
import fr.uco.billetterie.dto.LieuRequest;
import fr.uco.billetterie.dto.UtilisateurDto;
import fr.uco.billetterie.service.LieuService;
import fr.uco.billetterie.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Tag(name = "Lieux et comptes")
public class ReferentielApiController {

    private final LieuService lieuService;
    private final UtilisateurService utilisateurService;

    public ReferentielApiController(LieuService lieuService, UtilisateurService utilisateurService) {
        this.lieuService = lieuService;
        this.utilisateurService = utilisateurService;
    }

    @GetMapping("/lieux")
    @Operation(summary = "Lister les lieux (public)")
    public List<LieuDto> lieux() {
        return lieuService.lister();
    }

    @PostMapping("/lieux")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un lieu (organisateur)")
    public LieuDto creerLieu(@Valid @RequestBody LieuRequest demande) {
        return lieuService.creer(demande);
    }

    @PostMapping("/utilisateurs")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un compte client (public)")
    public UtilisateurDto inscrire(@Valid @RequestBody InscriptionRequest demande) {
        return utilisateurService.inscrire(demande);
    }
}
