package tn.esprit.speakup.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.speakup.exam.model.enums.Certification;
import tn.esprit.speakup.exam.model.enums.Langue;

// Corps de PUT /api/sessions/{id} : pas d'apprenantId, une session ne change pas de propriétaire
public record SessionUpdateRequest(
        @NotNull Langue langue,
        @NotNull Certification certification,
        @NotBlank String niveauVise,        // B1, B2, C1, C2
        String typeTache) {}                // optionnel : MONOLOGUE, ENTRETIEN...
