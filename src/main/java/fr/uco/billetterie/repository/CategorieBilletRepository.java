package fr.uco.billetterie.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uco.billetterie.entity.CategorieBillet;

public interface CategorieBilletRepository extends JpaRepository<CategorieBillet, Long> {

    List<CategorieBillet> findByEvenementId(Long evenementId);

    /** Meme principe que EvenementRepository.prendrePlaces, au niveau de la categorie. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CategorieBillet c set c.placesReservees = c.placesReservees + :nb
            where c.id = :id and c.placesReservees + :nb <= c.nbPlaces
            """)
    int prendrePlaces(@Param("id") Long id, @Param("nb") int nb);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CategorieBillet c set c.placesReservees = c.placesReservees - :nb where c.id = :id")
    int libererPlaces(@Param("id") Long id, @Param("nb") int nb);
}
