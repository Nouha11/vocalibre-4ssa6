package tn.esprit.speakup.exam.dto;

import tn.esprit.speakup.exam.model.NoteExamen;

// JSON renvoyé à certification-service (miroir de son NoteExamenDto)
public record NoteExamenDto(Long id, double noteEstimee, Double noteAjusteeFormateur, boolean validee) {

    public static NoteExamenDto from(NoteExamen n) {
        if (n == null) return null;
        return new NoteExamenDto(n.getId(), n.getNoteEstimee(), n.getNoteAjusteeFormateur(), n.isValidee());
    }
}
