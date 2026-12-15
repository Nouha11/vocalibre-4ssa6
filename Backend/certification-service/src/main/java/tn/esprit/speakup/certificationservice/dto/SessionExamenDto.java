package tn.esprit.speakup.certificationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.speakup.certificationservice.enums.Langue;

/**
 * Miroir partiel de SessionExamen (exam-service) retourné par GET /api/sessions?apprenantId=.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SessionExamenDto(
        Long id,
        String apprenantId,
        Langue langue,
        String niveauVise,
        String statut,
        NoteExamenDto noteExamen
) {}
