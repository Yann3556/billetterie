package fr.uco.billetterie.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import fr.uco.billetterie.dto.ExportResultat;
import fr.uco.billetterie.service.ExportService;

/** Execution periodique du job (cron dans application.properties). */
@Component
public class ExportPlanifie {

    private static final Logger log = LoggerFactory.getLogger(ExportPlanifie.class);

    private final ExportService exportService;

    public ExportPlanifie(ExportService exportService) {
        this.exportService = exportService;
    }

    @Scheduled(cron = "${billetterie.export.cron}")
    public void exporter() {
        ExportResultat resultat = exportService.exporterAutomatiquement();
        log.info("Export automatique {} : {} réservation(s) dans {}", resultat.statut(), resultat.nbReservations(),
                resultat.fichierReservations());
    }
}
