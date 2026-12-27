package fr.uco.billetterie.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import fr.uco.billetterie.batch.ExportReservationsJobConfig;
import fr.uco.billetterie.dto.ExportFiltre;
import fr.uco.billetterie.dto.ExportResultat;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.StatutReservation;
import fr.uco.billetterie.entity.Utilisateur;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;

/** Lance le job Spring Batch et donne acces aux fichiers generes. */
@Service
public class ExportService {

    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final JobLauncher jobLauncher;
    private final Job exportReservationsJob;
    private final UtilisateurService utilisateurService;
    private final EvenementService evenementService;
    private final Path dossier;

    public ExportService(JobLauncher jobLauncher, Job exportReservationsJob, UtilisateurService utilisateurService,
            EvenementService evenementService, @Value("${billetterie.export.dossier}") String dossier) {
        this.jobLauncher = jobLauncher;
        this.exportReservationsJob = exportReservationsJob;
        this.utilisateurService = utilisateurService;
        this.evenementService = evenementService;
        this.dossier = Path.of(dossier).toAbsolutePath().normalize();
    }

    /** Export a la demande : un organisateur n'exporte que les reservations de ses evenements. */
    public ExportResultat exporter(ExportFiltre filtre, String email) {
        Utilisateur utilisateur = chargerGestionnaire(email);
        if (filtre.getEvenementId() != null) {
            evenementService.consulterGere(filtre.getEvenementId(), email);
        }
        if (filtre.getDu() != null && filtre.getAu() != null && filtre.getAu().isBefore(filtre.getDu())) {
            throw new RegleMetierException("La date de fin doit être après la date de début");
        }
        Long organisateurId = utilisateur.getRole() == Role.ADMIN ? null : utilisateur.getId();
        return lancer(filtre, organisateurId, prefixe(utilisateur));
    }

    /** Export automatique : toutes les reservations confirmees. */
    public ExportResultat exporterAutomatiquement() {
        ExportFiltre filtre = new ExportFiltre();
        filtre.setStatut(StatutReservation.CONFIRMEE);
        return lancer(filtre, null, "auto_");
    }

    private ExportResultat lancer(ExportFiltre filtre, Long organisateurId, String prefixe) {
        String suffixe = prefixe + LocalDateTime.now().format(HORODATAGE) + ".json";
        String fichierReservations = "reservations_" + suffixe;
        String fichierStatistiques = "statistiques_" + suffixe;

        // Le nom de fichier, unique, distingue chaque execution du job
        JobParametersBuilder parametres = new JobParametersBuilder()
                .addString("fichierReservations", dossier.resolve(fichierReservations).toString())
                .addString("fichierStatistiques", dossier.resolve(fichierStatistiques).toString());
        if (organisateurId != null) {
            parametres.addLong("organisateurId", organisateurId);
        }
        if (filtre.getEvenementId() != null) {
            parametres.addLong("evenementId", filtre.getEvenementId());
        }
        if (filtre.getStatut() != null) {
            parametres.addString("statut", filtre.getStatut().name());
        }
        if (filtre.getDu() != null) {
            parametres.addString("du", filtre.getDu().toString());
        }
        if (filtre.getAu() != null) {
            parametres.addString("au", filtre.getAu().toString());
        }

        try {
            Files.createDirectories(dossier);
            JobExecution execution = jobLauncher.run(exportReservationsJob, parametres.toJobParameters());
            long nb = execution.getStepExecutions().stream()
                    .filter(s -> s.getStepName().equals(ExportReservationsJobConfig.STEP_EXPORT))
                    .mapToLong(StepExecution::getWriteCount).sum();
            return new ExportResultat(execution.getStatus().name(), nb, fichierReservations, fichierStatistiques);
        } catch (JobExecutionException e) {
            throw new IllegalStateException("Le job d'export n'a pas pu démarrer", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Fichiers visibles par l'utilisateur, du plus recent au plus ancien. */
    public List<String> listerFichiers(String email) {
        Utilisateur utilisateur = chargerGestionnaire(email);
        if (!Files.isDirectory(dossier)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            return fichiers.map(p -> p.getFileName().toString())
                    .filter(nom -> estVisible(nom, utilisateur))
                    .sorted(Comparator.comparing((String nom) -> nom.substring(nom.lastIndexOf('_'))).reversed()
                            .thenComparing(Comparator.naturalOrder()))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path trouverFichier(String nom, String email) {
        Path fichier = dossier.resolve(nom).normalize();
        if (!estVisible(nom, chargerGestionnaire(email)) || !fichier.startsWith(dossier)
                || !Files.isRegularFile(fichier)) {
            throw new RessourceIntrouvableException("Fichier introuvable : " + nom);
        }
        return fichier;
    }

    private boolean estVisible(String nom, Utilisateur utilisateur) {
        if (!nom.matches("(reservations|statistiques)_(auto|u\\d+)_[\\d-]+\\.json")) {
            return false;
        }
        return utilisateur.getRole() == Role.ADMIN || nom.contains("_" + prefixe(utilisateur));
    }

    private String prefixe(Utilisateur utilisateur) {
        return "u" + utilisateur.getId() + "_";
    }

    private Utilisateur chargerGestionnaire(String email) {
        Utilisateur utilisateur = utilisateurService.charger(email);
        if (utilisateur.getRole() == Role.CLIENT) {
            throw new AccesInterditException("Les exports sont réservés aux organisateurs");
        }
        return utilisateur;
    }
}
