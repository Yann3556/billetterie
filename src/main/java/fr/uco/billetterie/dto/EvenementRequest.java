package fr.uco.billetterie.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Utilise a la fois par le formulaire Thymeleaf et par l'API (JSON). */
public class EvenementRequest {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 150, message = "150 caractères maximum")
    private String nom;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "2000 caractères maximum")
    private String description;

    @NotNull(message = "La date est obligatoire")
    @Future(message = "La date doit être dans le futur")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime date;

    @NotNull(message = "Le lieu est obligatoire")
    private Long lieuId;

    @NotNull(message = "La capacité est obligatoire")
    @Min(value = 1, message = "La capacité doit être au moins 1")
    private Integer capaciteMax;

    public EvenementRequest() {
    }

    public EvenementRequest(String nom, String description, LocalDateTime date, Long lieuId, Integer capaciteMax) {
        this.nom = nom;
        this.description = description;
        this.date = date;
        this.lieuId = lieuId;
        this.capaciteMax = capaciteMax;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public Long getLieuId() {
        return lieuId;
    }

    public void setLieuId(Long lieuId) {
        this.lieuId = lieuId;
    }

    public Integer getCapaciteMax() {
        return capaciteMax;
    }

    public void setCapaciteMax(Integer capaciteMax) {
        this.capaciteMax = capaciteMax;
    }
}
