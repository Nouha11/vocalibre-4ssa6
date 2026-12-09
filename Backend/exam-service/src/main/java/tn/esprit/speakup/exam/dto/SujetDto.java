package tn.esprit.speakup.exam.dto;

import java.util.List;
import java.util.Set;

public record SujetDto(
        Long id,
        String intitule,
        String theme,
        String langue,
        String niveau,
        String typeTache,
        String documentDeclencheur,
        int dureePreparationSec,
        int dureeParoleSec,
        List<String> relances,
        Set<String> competencesCiblees,
        String auteurId) {}