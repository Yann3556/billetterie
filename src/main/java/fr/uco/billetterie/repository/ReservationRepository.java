package fr.uco.billetterie.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uco.billetterie.entity.Reservation;
import fr.uco.billetterie.entity.StatutReservation;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
            select r from Reservation r join fetch r.client join fetch r.evenement e join fetch e.lieu
            where r.id = :id
            """)
    Optional<Reservation> trouverDetail(@Param("id") Long id);

    @Query("""
            select r from Reservation r join fetch r.client c join fetch r.evenement e join fetch e.lieu
            where c.email = :email order by r.dateReservation desc
            """)
    List<Reservation> trouverParClient(@Param("email") String email);

    @Query("""
            select r from Reservation r join fetch r.client join fetch r.evenement e join fetch e.lieu
            where e.id = :evenementId order by r.dateReservation desc
            """)
    List<Reservation> trouverParEvenement(@Param("evenementId") Long evenementId);

    @Query("select r.id from Reservation r where r.evenement.id = :evenementId and r.statut = :statut order by r.id")
    List<Long> trouverIds(@Param("evenementId") Long evenementId, @Param("statut") StatutReservation statut);

    boolean existsByEvenementId(Long evenementId);

    /** @return 0 si la reservation n'etait plus dans l'ancien statut (double annulation) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Reservation r set r.statut = :nouveau where r.id = :id and r.statut = :ancien")
    int changerStatut(@Param("id") Long id, @Param("ancien") StatutReservation ancien,
            @Param("nouveau") StatutReservation nouveau);
}
