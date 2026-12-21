package tn.esprit.spring.contentservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import tn.esprit.spring.contentservice.entity.ProfilErreurs;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;

/**
 * Une erreur recurrente d'un apprenant : JSON de GET /api/analyses/apprenants/{id}/erreurs (analysis-service).
 * Meme forme que ProfilErreurs, pour que le repli local donne le meme resultat.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ErreurDto(Langue langue, TypeErreur typeErreur, int occurrences) {

    public static ErreurDto from(ProfilErreurs p) {
        return new ErreurDto(p.getLangue(), p.getTypeErreur(), p.getOccurrences());
    }
}
