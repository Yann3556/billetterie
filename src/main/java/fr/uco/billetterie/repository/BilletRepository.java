package fr.uco.billetterie.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uco.billetterie.entity.Billet;
import fr.uco.billetterie.entity.StatutReservation;

public interface BilletRepository extends JpaRepository<Billet, Long> {

    boolean existsByCategorieId(Long categorieId);

    /** Chiffre d'affaires par categorie : lignes [id de la categorie, somme des prix]. */
    @Query("""
            select c.id, sum(b.prix) from Billet b join b.categorie c join b.reservation r
            where r.evenement.id = :evenementId and r.statut = :statut
            group by c.id
            """)
    List<Object[]> chiffreAffairesParCategorie(@Param("evenementId") Long evenementId,
            @Param("statut") StatutReservation statut);
}
