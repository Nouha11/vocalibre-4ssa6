package tn.esprit.spring.objectifservice.dto;

/**
 * DTO distant : cles du JSON renvoye par CERTIFICATION-SERVICE pour GET /api/regles.
 */
public record RegleDto(Long id, String niveau, Double noteMinimale, Integer nbSessionsMin) {
}
