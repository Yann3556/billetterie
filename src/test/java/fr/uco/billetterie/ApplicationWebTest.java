package fr.uco.billetterie;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import fr.uco.billetterie.dto.ReservationDto;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.service.ReservationService;

/** Securite et validation de l'API, et affichage de toutes les pages. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationWebTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JeuDeTest jeu;
    @Autowired
    private ReservationService reservationService;

    @Test
    void droitsDeLApi() throws Exception {
        String organisateur = jeu.utilisateur(Role.ORGANISATEUR);
        String client = jeu.utilisateur(Role.CLIENT);
        Long evenementId = jeu.evenement(organisateur, 10);
        Long categorieId = jeu.categorie(organisateur, evenementId, "Standard", "10.00", 2);

        mvc.perform(get("/api/evenements")).andExpect(status().isOk());
        mvc.perform(get("/api/evenements/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/reservations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/evenements/" + evenementId + "/ventes").with(httpBasic(client, "password")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/evenements/" + evenementId + "/ventes").with(httpBasic(organisateur, "password")))
                .andExpect(status().isOk());
        mvc.perform(post("/api/evenements").with(httpBasic(organisateur, "password"))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());

        String corps = "{\"evenementId\":" + evenementId + ",\"lignes\":[{\"categorieId\":" + categorieId
                + ",\"quantite\":2}]}";
        mvc.perform(post("/api/reservations").with(httpBasic(client, "password"))
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isCreated());
        mvc.perform(post("/api/reservations").with(httpBasic(client, "password"))
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isConflict());
    }

    @Test
    void toutesLesPagesSAffichent() throws Exception {
        String organisateur = jeu.utilisateur(Role.ORGANISATEUR);
        String client = jeu.utilisateur(Role.CLIENT);
        Long evenementId = jeu.evenement(organisateur, 10);
        Long categorieId = jeu.categorie(organisateur, evenementId, "Standard", "10.00", 5);
        ReservationDto reservation = reservationService
                .reserver(JeuDeTest.demande(evenementId, categorieId, 1), client);

        for (String url : new String[] {"/", "/?recherche=concert", "/evenements/" + evenementId, "/connexion",
                "/inscription", "/v3/api-docs"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
        for (String url : new String[] {"/", "/evenements/" + evenementId, "/reservations",
                "/reservations/" + reservation.id()}) {
            mvc.perform(get(url).with(user(client).roles("CLIENT"))).andExpect(status().isOk());
        }
        for (String url : new String[] {"/organisateur", "/organisateur/evenements/" + evenementId,
                "/organisateur/evenements/nouveau", "/organisateur/evenements/" + evenementId + "/modifier",
                "/organisateur/lieux/nouveau", "/organisateur/exports"}) {
            mvc.perform(get(url).with(user(organisateur).roles("ORGANISATEUR"))).andExpect(status().isOk());
        }
        mvc.perform(get("/evenements/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/organisateur").with(user(client).roles("CLIENT"))).andExpect(status().isForbidden());
    }
}
