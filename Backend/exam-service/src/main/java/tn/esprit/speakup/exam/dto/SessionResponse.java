package tn.esprit.speakup.exam.dto;

import tn.esprit.speakup.exam.model.enums.StatutSession;

public record SessionResponse(Long sessionId, StatutSession statut, SujetDto sujet) {}