package tn.esprit.spring.objectifservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.NiveauCECRL;

import java.time.LocalDate;

/** Corps de POST /api/objectifs. */
public record ObjectifRequest(
        @NotBlank String apprenantId,
        @NotNull Certification certification,
        @NotNull Langue langue,
        @NotNull NiveauCECRL niveauCible,
        @NotNull LocalDate dateExamen) {
}
