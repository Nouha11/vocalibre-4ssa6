package tn.esprit.speakup.feedback.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import tn.esprit.speakup.feedback.entity.enums.StatutCorrection;

import java.time.LocalDate;

/**
 * Corps de PUT /api/corrections/{id} : tous les champs sont facultatifs
 * (un champ absent n'est pas modifie). L'enregistrement et le formateur ne changent pas.
 */
public record CorrectionUpdateRequest(
        @DecimalMin("0") @DecimalMax("20") Double prononciation,
        @DecimalMin("0") @DecimalMax("20") Double fluidite,
        @DecimalMin("0") @DecimalMax("20") Double intonation,
        @DecimalMin("0") @DecimalMax("20") Double lexique,
        @DecimalMin("0") @DecimalMax("20") Double grammaire,
        @DecimalMin("0") @DecimalMax("20") Double coherence,
        String commentaireGeneral,
        LocalDate dateCorrection,
        StatutCorrection statut) {
}
