package fr.uco.billetterie.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uco.billetterie.dto.LieuDto;
import fr.uco.billetterie.dto.LieuRequest;
import fr.uco.billetterie.entity.Lieu;
import fr.uco.billetterie.repository.LieuRepository;

@Service
public class LieuService {

    private final LieuRepository lieuRepository;

    public LieuService(LieuRepository lieuRepository) {
        this.lieuRepository = lieuRepository;
    }

    @Transactional(readOnly = true)
    public List<LieuDto> lister() {
        return lieuRepository.findAllByOrderByVilleAscNomAsc().stream().map(LieuDto::de).toList();
    }

    @Transactional
    public LieuDto creer(LieuRequest demande) {
        Lieu lieu = new Lieu(demande.getNom().trim(), demande.getAdresse().trim(), demande.getVille().trim(),
                demande.getCapacite());
        return LieuDto.de(lieuRepository.save(lieu));
    }
}
