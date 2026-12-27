package fr.uco.billetterie.batch;

import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.database.JpaPagingItemReader;
import org.springframework.batch.item.database.builder.JpaPagingItemReaderBuilder;
import org.springframework.batch.item.json.JacksonJsonObjectMarshaller;
import org.springframework.batch.item.json.JsonFileItemWriter;
import org.springframework.batch.item.json.builder.JsonFileItemWriterBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

import com.fasterxml.jackson.databind.ObjectMapper;

import fr.uco.billetterie.entity.Reservation;
import fr.uco.billetterie.entity.StatutReservation;
import jakarta.persistence.EntityManagerFactory;

/**
 * Job en deux etapes :
 * 1. exporterReservations : base -> filtre -> fichier JSON (par paquets de 50)
 * 2. genererStatistiques : lit le fichier produit et ecrit les statistiques
 */
@Configuration
public class ExportReservationsJobConfig {

    public static final String STEP_EXPORT = "exporterReservations";
    private static final int TAILLE_PAQUET = 50;

    @Bean
    public Job exportReservationsJob(JobRepository jobRepository,
            @Qualifier("exporterReservationsStep") Step exporterReservationsStep,
            @Qualifier("genererStatistiquesStep") Step genererStatistiquesStep) {
        return new JobBuilder("exportReservationsJob", jobRepository)
                .start(exporterReservationsStep)
                .next(genererStatistiquesStep)
                .build();
    }

    @Bean
    public Step exporterReservationsStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            JpaPagingItemReader<Reservation> reservationReader,
            ItemProcessor<Reservation, ReservationExport> reservationProcessor,
            JsonFileItemWriter<ReservationExport> reservationWriter) {
        return new StepBuilder(STEP_EXPORT, jobRepository)
                .<Reservation, ReservationExport>chunk(TAILLE_PAQUET, transactionManager)
                .reader(reservationReader)
                .processor(reservationProcessor)
                .writer(reservationWriter)
                .build();
    }

    /** La requete ne contient que les criteres renseignes. */
    @Bean
    @StepScope
    public JpaPagingItemReader<Reservation> reservationReader(EntityManagerFactory entityManagerFactory,
            @Value("#{jobParameters['organisateurId']}") Long organisateurId,
            @Value("#{jobParameters['evenementId']}") Long evenementId,
            @Value("#{jobParameters['statut']}") String statut,
            @Value("#{jobParameters['du']}") String du,
            @Value("#{jobParameters['au']}") String au) {
        StringBuilder requete = new StringBuilder("select r from Reservation r join fetch r.client"
                + " join fetch r.evenement e join fetch e.lieu where 1 = 1");
        Map<String, Object> valeurs = new HashMap<>();
        if (organisateurId != null) {
            requete.append(" and e.organisateur.id = :organisateurId");
            valeurs.put("organisateurId", organisateurId);
        }
        if (evenementId != null) {
            requete.append(" and e.id = :evenementId");
            valeurs.put("evenementId", evenementId);
        }
        if (statut != null) {
            requete.append(" and r.statut = :statut");
            valeurs.put("statut", StatutReservation.valueOf(statut));
        }
        if (du != null) {
            requete.append(" and r.dateReservation >= :du");
            valeurs.put("du", LocalDate.parse(du).atStartOfDay());
        }
        if (au != null) {
            requete.append(" and r.dateReservation < :au");
            valeurs.put("au", LocalDate.parse(au).plusDays(1).atStartOfDay());
        }
        requete.append(" order by r.id");

        return new JpaPagingItemReaderBuilder<Reservation>()
                .name("reservationReader")
                .entityManagerFactory(entityManagerFactory)
                .queryString(requete.toString())
                .parameterValues(valeurs)
                .pageSize(TAILLE_PAQUET)
                .build();
    }

    @Bean
    public ItemProcessor<Reservation, ReservationExport> reservationProcessor() {
        return ReservationExport::de;
    }

    @Bean
    @StepScope
    public JsonFileItemWriter<ReservationExport> reservationWriter(ObjectMapper objectMapper,
            @Value("#{jobParameters['fichierReservations']}") String fichier) {
        return new JsonFileItemWriterBuilder<ReservationExport>()
                .name("reservationWriter")
                .resource(new FileSystemResource(fichier))
                .jsonObjectMarshaller(new JacksonJsonObjectMarshaller<>(objectMapper))
                .build();
    }

    @Bean
    public Step genererStatistiquesStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
            ObjectMapper objectMapper) {
        return new StepBuilder("genererStatistiques", jobRepository)
                .tasklet((contribution, contexte) -> {
                    Map<String, Object> parametres = contexte.getStepContext().getJobParameters();
                    File entree = new File((String) parametres.get("fichierReservations"));
                    File sortie = new File((String) parametres.get("fichierStatistiques"));
                    List<ReservationExport> reservations = Arrays
                            .asList(objectMapper.readValue(entree, ReservationExport[].class));
                    objectMapper.writerWithDefaultPrettyPrinter()
                            .writeValue(sortie, StatistiquesExport.calculer(reservations));
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}
