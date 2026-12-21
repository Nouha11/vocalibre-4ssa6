package tn.esprit.speakup.analysis.dto;

/**
 * Erreur recurrente d'un apprenant : JSON de GET /api/analyses/apprenants/{id}/erreurs.
 * Contrat avec content-service (son ErreurDto a exactement ces champs).
 */
public record ErreurDto(String langue, String typeErreur, int occurrences) {}
