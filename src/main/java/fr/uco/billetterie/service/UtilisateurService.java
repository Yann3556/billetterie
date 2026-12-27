package fr.uco.billetterie.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uco.billetterie.dto.InscriptionRequest;
import fr.uco.billetterie.dto.UtilisateurDto;
import fr.uco.billetterie.entity.Evenement;
import fr.uco.billetterie.entity.Role;
import fr.uco.billetterie.entity.Utilisateur;
import fr.uco.billetterie.exception.AccesInterditException;
import fr.uco.billetterie.exception.RegleMetierException;
import fr.uco.billetterie.exception.RessourceIntrouvableException;
import fr.uco.billetterie.repository.UtilisateurRepository;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** L'inscription publique cree toujours un CLIENT. */
    @Transactional
    public UtilisateurDto inscrire(InscriptionRequest demande) {
        String email = demande.getEmail().trim().toLowerCase(Locale.ROOT);
        if (utilisateurRepository.existsByEmail(email)) {
            throw new RegleMetierException("Un compte existe déjà avec cet email");
        }
        Utilisateur u = new Utilisateur(demande.getNom().trim(), email,
                passwordEncoder.encode(demande.getMotDePasse()), Role.CLIENT);
        return UtilisateurDto.de(utilisateurRepository.save(u));
    }

    @Transactional(readOnly = true)
    public UtilisateurDto consulter(String email) {
        return UtilisateurDto.de(charger(email));
    }

    public Utilisateur charger(String email) {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable : " + email));
    }

    /** Un organisateur ne gere que ses evenements ; l'administrateur gere tout. */
    public void verifierGestionnaire(Evenement evenement, String email) {
        if (!estGestionnaire(evenement, email)) {
            throw new AccesInterditException("Cet événement appartient à un autre organisateur");
        }
    }

    public boolean estGestionnaire(Evenement evenement, String email) {
        Utilisateur u = charger(email);
        return u.getRole() == Role.ADMIN
                || (u.getRole() == Role.ORGANISATEUR && evenement.getOrganisateur().getId().equals(u.getId()));
    }
}
