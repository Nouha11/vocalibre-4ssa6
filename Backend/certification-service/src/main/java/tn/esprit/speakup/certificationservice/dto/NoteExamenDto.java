package tn.esprit.speakup.certificationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Miroir partiel de NoteExamen (exam-service) pour la désérialisation Feign.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NoteExamenDto(
        Long id,
        Double noteEstimee,
        Double noteAjusteeFormateur,
        Boolean validee
) {
    /**
     * Retourne la note finale : la note ajustée par le formateur si présente, sinon la note estimée.
     */
    public Double noteFinale() {
        return noteAjusteeFormateur != null ? noteAjusteeFormateur : noteEstimee;
    }
}
