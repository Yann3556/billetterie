package fr.uco.billetterie.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uco.billetterie.entity.Lieu;

public interface LieuRepository extends JpaRepository<Lieu, Long> {

    List<Lieu> findAllByOrderByVilleAscNomAsc();
}
