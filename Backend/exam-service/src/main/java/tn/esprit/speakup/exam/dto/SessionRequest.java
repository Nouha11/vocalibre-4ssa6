package tn.esprit.speakup.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.speakup.exam.model.enums.Certification;
import tn.esprit.speakup.exam.model.enums.Langue;

public record SessionRequest(
        @NotBlank String apprenantId,       // plus tard : claim "sub" du JWT Keycloak
        @NotNull Langue langue,
        @NotNull Certification certification,
        @NotBlank String niveauVise,        // B1, B2, C1, C2
        String typeTache) {}                // optionnel : MONOLOGUE, ENTRETIEN...