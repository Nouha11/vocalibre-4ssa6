package tn.esprit.spring.contentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;

import java.util.List;

/** Corps de requete : un parcours et la liste ordonnee des id de ses sujets. */
public record ParcoursRequest(@NotBlank String titre, String description,
                              @NotNull Langue langue, @NotNull NiveauCECRL niveau,
                              String auteurId, List<@NotNull Long> sujetIds) {
}
