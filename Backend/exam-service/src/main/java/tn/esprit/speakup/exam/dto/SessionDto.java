package tn.esprit.speakup.exam.dto;

import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.Langue;
import tn.esprit.speakup.exam.model.enums.StatutSession;

// JSON d'une session : GET /api/sessions?apprenantId= (appelé par certification) et GET /api/sessions/{id}
public record SessionDto(Long id, String apprenantId, Langue langue, String niveauVise,
                         StatutSession statut, NoteExamenDto noteExamen) {

    public static SessionDto from(SessionExamen s) {
        return new SessionDto(s.getId(), s.getApprenantId(), s.getLangue(), s.getNiveauVise(),
                s.getStatut(), NoteExamenDto.from(s.getNoteExamen()));
    }
}
