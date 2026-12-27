package fr.uco.billetterie;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.service.EvenementService;
import fr.uco.billetterie.service.ReservationService;

/** Point de vigilance du sujet : jamais plus de billets vendus que de places. */
@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrenceTest {

    @Autowired
    private JeuDeTest jeu;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private EvenementService evenementService;

    @Test
    void vingtReservationsSimultaneesPourCinqPlaces() throws Exception {
        String organisateur = jeu.utilisateur(Role.ORGANISATEUR);
        String client = jeu.utilisateur(Role.CLIENT);
        Long evenementId = jeu.evenement(organisateur, 5);
        Long categorieId = jeu.categorie(organisateur, evenementId, "Standard", "10.00", 5);

        ExecutorService executeur = Executors.newFixedThreadPool(20);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            resultats.add(executeur.submit(() -> {
                depart.await();
                try {
                    reservationService.reserver(JeuDeTest.demande(evenementId, categorieId, 1), client);
                    return true;
                } catch (RegleMetierException e) {
                    return false;
                }
            }));
        }
        depart.countDown();

        int reussites = 0;
        for (Future<Boolean> resultat : resultats) {
            if (resultat.get()) {
                reussites++;
            }
        }
        executeur.shutdown();

        assertEquals(5, reussites);
        assertEquals(0, evenementService.consulter(evenementId).placesRestantes());
        assertEquals(5, reservationService.mesReservations(client).size());
    }
}
