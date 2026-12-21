package tn.esprit.speakup.exam.dto;

import jakarta.validation.constraints.NotNull;

// POST /api/sessions/{id}/reponses : rattache l'enregistrement (recording-service) à une étape
// ordre = numéro de la question (1, 2, 3...) comme dans le dossier technique §7.4
public record ReponseRequest(@NotNull Integer ordre, @NotNull Long enregistrementId) {}
