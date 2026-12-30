package tn.esprit.speakup.feedback.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.speakup.feedback.entity.enums.StatutCorrection;

import java.time.LocalDate;

/** Corps de POST /api/corrections. Le formateur n'y est pas : il est lu dans le jeton. */
public record CorrectionRequest(
        @NotNull Long enregistrementId,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double prononciation,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double fluidite,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double intonation,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double lexique,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double grammaire,
        @NotNull @DecimalMin("0") @DecimalMax("20") Double coherence,
        @NotBlank String commentaireGeneral,
        LocalDate dateCorrection,      // facultative : date du jour par defaut
        StatutCorrection statut) {     // facultatif : BROUILLON par defaut
}
