package fr.uco.billetterie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import fr.uco.billetterie.dto.ExportFiltre;
import fr.uco.billetterie.dto.ExportResultat;
import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.StatutReservation;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.service.ExportService;
import fr.uco.billetterie.service.ReservationService;

@SpringBootTest
@ActiveProfiles("test")
class ExportReservationsJobTest {

    @Autowired
    private JeuDeTest jeu;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private ExportService exportService;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void exporteLesReservationsFiltreesEtLesStatistiques() throws Exception {
        String organisateur = jeu.utilisateur(Role.ORGANISATEUR);
        String client = jeu.utilisateur(Role.CLIENT);
        Long evenementId = jeu.evenement(organisateur, 100);
        Long categorieId = jeu.categorie(organisateur, evenementId, "Standard", "20.00", 100);
        ReservationDto gardee = reservationService.reserver(JeuDeTest.demande(evenementId, categorieId, 2), client);
        ReservationDto annulee = reservationService.reserver(JeuDeTest.demande(evenementId, categorieId, 1), client);
        reservationService.annuler(annulee.id(), client);

        // sans filtre : les deux reservations
        ExportResultat tout = exportService.exporter(new ExportFiltre(), organisateur);
        assertEquals("COMPLETED", tout.statut());
        assertEquals(2, tout.nbReservations());

        // filtre par statut
        ExportFiltre filtre = new ExportFiltre();
        filtre.setEvenementId(evenementId);
        filtre.setStatut(StatutReservation.CONFIRMEE);
        ExportResultat confirmees = exportService.exporter(filtre, organisateur);

        JsonNode reservations = objectMapper.readTree(
                exportService.trouverFichier(confirmees.fichierReservations(), organisateur).toFile());
        assertEquals(1, reservations.size());
        assertEquals(gardee.id().longValue(), reservations.get(0).get("id").asLong());
        assertEquals(2, reservations.get(0).get("billets").size());

        JsonNode statistiques = objectMapper.readTree(
                exportService.trouverFichier(confirmees.fichierStatistiques(), organisateur).toFile());
        assertEquals(2, statistiques.get("billetsVendus").asInt());
        assertEquals(40.0, statistiques.get("chiffreAffaires").asDouble());

        // un autre organisateur n'a pas acces au fichier
        String autre = jeu.utilisateur(Role.ORGANISATEUR);
        assertThrows(RessourceIntrouvableException.class,
                () -> exportService.trouverFichier(confirmees.fichierReservations(), autre));
    }
}
