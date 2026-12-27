package fr.uco.billetterie.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class InscriptionRequest {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "100 caractères maximum")
    private String nom;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Email invalide")
    @Size(max = 150, message = "150 caractères maximum")
    private String email;

    @NotNull(message = "Le mot de passe est obligatoire")
    @Size(min = 8, max = 72, message = "Entre 8 et 72 caractères")
    private String motDePasse;

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
