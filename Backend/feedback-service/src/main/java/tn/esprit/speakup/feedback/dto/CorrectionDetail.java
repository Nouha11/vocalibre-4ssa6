package tn.esprit.speakup.feedback.dto;

import tn.esprit.speakup.feedback.entity.Correction;

/** Une correction enrichie avec l'enregistrement recupere aupres de recording-service. */
public record CorrectionDetail(Correction correction, EnregistrementDto enregistrement) {
}
