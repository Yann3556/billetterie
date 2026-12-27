package fr.uco.billetterie.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CategorieRequest {

    @NotBlank(message = "Le nom de la catégorie est obligatoire")
    @Size(max = 50, message = "Nom de catégorie : 50 caractères maximum")
    private String nom;

    @NotNull(message = "Le tarif est obligatoire")
    @DecimalMin(value = "0", message = "Le tarif ne peut pas être négatif")
    @Digits(integer = 6, fraction = 2, message = "Tarif invalide (2 décimales maximum)")
    private BigDecimal tarif;

    @NotNull(message = "Le nombre de places est obligatoire")
    @Min(value = 1, message = "Il faut au moins 1 place")
    private Integer nbPlaces;

    public CategorieRequest() {
    }

    public CategorieRequest(String nom, BigDecimal tarif, Integer nbPlaces) {
        this.nom = nom;
        this.tarif = tarif;
        this.nbPlaces = nbPlaces;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public BigDecimal getTarif() {
        return tarif;
    }

    public void setTarif(BigDecimal tarif) {
        this.tarif = tarif;
    }

    public Integer getNbPlaces() {
        return nbPlaces;
    }

    public void setNbPlaces(Integer nbPlaces) {
        this.nbPlaces = nbPlaces;
    }
}
