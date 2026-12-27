package fr.uco.billetterie.api;

import java.security.Principal;
import java.util.List;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.uco.billetterie.dto.ExportFiltre;
import fr.uco.billetterie.dto.ExportResultat;
import fr.uco.billetterie.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/exports")
@Tag(name = "Exports Batch", description = "Export JSON des réservations avec Spring Batch (organisateur)")
public class ExportApiController {

    private final ExportService exportService;

    public ExportApiController(ExportService exportService) {
        this.exportService = exportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Lancer le job d'export", description = "Tous les critères sont facultatifs : {} exporte tout.")
    public ExportResultat exporter(@RequestBody ExportFiltre filtre, Principal principal) {
        return exportService.exporter(filtre, principal.getName());
    }

    @GetMapping
    @Operation(summary = "Lister les fichiers générés")
    public List<String> lister(Principal principal) {
        return exportService.listerFichiers(principal.getName());
    }

    @GetMapping("/{fichier}")
    @Operation(summary = "Télécharger un fichier")
    public ResponseEntity<Resource> telecharger(@PathVariable("fichier") String fichier, Principal principal) {
        Resource contenu = new FileSystemResource(exportService.trouverFichier(fichier, principal.getName()).toFile());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fichier + "\"")
                .body(contenu);
    }
}
