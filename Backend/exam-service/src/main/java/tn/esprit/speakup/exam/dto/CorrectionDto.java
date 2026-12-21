package tn.esprit.speakup.exam.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Miroir partiel de Correction (feedback-service) : on ne garde que les champs utiles
@JsonIgnoreProperties(ignoreUnknown = true)
public record CorrectionDto(Long id, Long enregistrementId, Double noteGlobale, String statut) {}
