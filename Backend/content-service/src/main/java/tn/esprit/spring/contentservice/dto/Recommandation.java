package tn.esprit.spring.contentservice.dto;

import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;

/** Un sujet recommande et l'erreur qu'il aide a travailler. */
public record Recommandation(TypeErreur erreurCiblee, int occurrences, SujetOral sujet) {
}
