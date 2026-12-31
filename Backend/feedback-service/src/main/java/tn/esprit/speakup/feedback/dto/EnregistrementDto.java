package tn.esprit.speakup.feedback.dto;

import java.time.LocalDateTime;

/**
 * DTO distant : reprend exactement les cles du JSON renvoye par
 * RECORDING-SERVICE pour GET /api/enregistrements/{id}.
 */
public record EnregistrementDto(
        Long id,
        Long utilisateurId,
        Long sujetId,
        String langue,          // FR ou EN
        String nomFichier,
        String cheminStockage,
        Integer dureeSecondes,
        String statut,          // UPLOADED, PENDING_ANALYSIS, ANALYZING, ANALYZED, FAILED
        LocalDateTime dateCreation) {
}
