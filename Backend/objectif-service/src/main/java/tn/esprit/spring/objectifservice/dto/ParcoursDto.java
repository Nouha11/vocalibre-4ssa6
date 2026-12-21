package tn.esprit.spring.objectifservice.dto;

/**
 * DTO distant : cles utiles du JSON renvoye par CONTENT-SERVICE pour GET /api/parcours
 * (les autres cles, comme la liste des sujets, sont ignorees).
 */
public record ParcoursDto(Long id, String titre, String description, String langue, String niveau) {
}
