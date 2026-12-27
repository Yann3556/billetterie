package fr.uco.billetterie.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.uco.billetterie.dto.ReservationRequest;

/** Quantites saisies sur la page d'un evenement : id de la categorie -> nombre de billets. */
public class ReservationForm {

    private Map<Long, Integer> quantites = new LinkedHashMap<>();

    public Map<Long, Integer> getQuantites() {
        return quantites;
    }

    public void setQuantites(Map<Long, Integer> quantites) {
        this.quantites = quantites;
    }

    public ReservationRequest versDemande(Long evenementId) {
        List<ReservationRequest.Ligne> lignes = quantites.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() != 0)
                .map(e -> new ReservationRequest.Ligne(e.getKey(), e.getValue()))
                .toList();
        return new ReservationRequest(evenementId, lignes);
    }
}
