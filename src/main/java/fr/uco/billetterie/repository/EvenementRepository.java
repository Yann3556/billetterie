package fr.uco.billetterie.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uco.billetterie.entity.Evenement;
import fr.uco.billetterie.entity.StatutEvenement;
import jakarta.persistence.LockModeType;

public interface EvenementRepository extends JpaRepository<Evenement, Long> {

    /** Le motif est deja en minuscules et entoure de % (voir EvenementService). */
    @Query("""
            select e from Evenement e join fetch e.lieu l join fetch e.organisateur
            where e.statut = :statut and e.dateEvenement > :apres
              and (lower(e.nom) like :motif or lower(e.description) like :motif
                   or lower(l.nom) like :motif or lower(l.ville) like :motif)
            order by e.dateEvenement
            """)
    List<Evenement> rechercher(@Param("statut") StatutEvenement statut, @Param("apres") LocalDateTime apres,
            @Param("motif") String motif);

    @Query("""
            select e from Evenement e join fetch e.lieu join fetch e.organisateur o
            where o.email = :email order by e.dateEvenement desc
            """)
    List<Evenement> trouverParOrganisateur(@Param("email") String email);

    @Query("select e from Evenement e join fetch e.lieu join fetch e.organisateur order by e.dateEvenement desc")
    List<Evenement> trouverTous();

    /** SELECT ... FOR UPDATE : bloque les reservations pendant qu'on modifie l'evenement. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evenement e where e.id = :id")
    Optional<Evenement> verrouiller(@Param("id") Long id);

    /**
     * Prend nb places si et seulement si la capacite le permet. Le test et la mise
     * a jour se font dans la meme requete : deux reservations simultanees ne peuvent
     * pas prendre la meme place.
     *
     * @return 1 si les places ont ete prises, 0 sinon
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Evenement e set e.placesReservees = e.placesReservees + :nb
            where e.id = :id and e.statut = :statut and e.placesReservees + :nb <= e.capaciteMax
            """)
    int prendrePlaces(@Param("id") Long id, @Param("nb") int nb, @Param("statut") StatutEvenement statut);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Evenement e set e.placesReservees = e.placesReservees - :nb where e.id = :id")
    int libererPlaces(@Param("id") Long id, @Param("nb") int nb);
}
