package tn.esprit.spring.objectifservice.dto;

import tn.esprit.spring.objectifservice.entity.enums.StatutObjectif;

import java.time.LocalDate;

/** Corps de PUT /api/objectifs/{id} : changer la date d'examen ou le statut (champs facultatifs). */
public record ObjectifUpdateRequest(LocalDate dateExamen, StatutObjectif statut) {
}
