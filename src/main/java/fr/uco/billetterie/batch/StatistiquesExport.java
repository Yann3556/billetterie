package fr.uco.billetterie.batch;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import fr.uco.billetterie.entity.StatutReservation;

/** Statistiques calculees sur les reservations exportees. Les ventes ne comptent que les CONFIRMEE. */
public record StatistiquesExport(LocalDateTime genereLe, int nbReservations, int nbConfirmees, int nbAnnulees,
        int billetsVendus, BigDecimal chiffreAffaires, List<VentesEvenement> parEvenement) {

    public record VentesEvenement(Long evenementId, String evenement, int reservationsConfirmees, int billetsVendus,
            BigDecimal chiffreAffaires) {

        private VentesEvenement plus(ReservationExport r) {
            return new VentesEvenement(evenementId, evenement, reservationsConfirmees + 1,
                    billetsVendus + r.billets().size(), chiffreAffaires.add(r.montantTotal()));
        }
    }

    public static StatistiquesExport calculer(List<ReservationExport> reservations) {
        Map<Long, VentesEvenement> parEvenement = new TreeMap<>();
        int confirmees = 0;
        int billets = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (ReservationExport r : reservations) {
            if (r.statut() != StatutReservation.CONFIRMEE) {
                continue;
            }
            confirmees++;
            billets += r.billets().size();
            total = total.add(r.montantTotal());
            VentesEvenement actuel = parEvenement.getOrDefault(r.evenement().id(),
                    new VentesEvenement(r.evenement().id(), r.evenement().nom(), 0, 0, BigDecimal.ZERO));
            parEvenement.put(r.evenement().id(), actuel.plus(r));
        }
        return new StatistiquesExport(LocalDateTime.now(), reservations.size(), confirmees,
                reservations.size() - confirmees, billets, total, new ArrayList<>(parEvenement.values()));
    }
}
