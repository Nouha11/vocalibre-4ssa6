package tn.esprit.spring.contentservice.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import java.util.Comparator;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import tn.esprit.spring.contentservice.client.AnalysisClient;
import tn.esprit.spring.contentservice.dto.ErreurDto;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/recommandations")
@RequiredArgsConstructor
@Tag(name = "Recommandations", description = "Sujets cibles sur les erreurs recurrentes, calcules a la demande")
public class RecommandationController {

    /** Un sujet recommande et l'erreur qu'il aide a travailler. */
    public record Recommandation(TypeErreur erreurCiblee, int occurrences, SujetOral sujet) {}

    private final AnalysisClient analysisClient;
    private final SujetOralRepository sujetRepository;

    @GetMapping
    @Operation(summary = "Sujets recommandes : erreurs frequentes (analysis-service, repli ProfilErreurs) x competencesCiblees")
    @ApiResponse(responseCode = "200", description = "Sujets recommandes")
    @ApiResponse(responseCode = "400", description = "apprenantId manquant", content = @Content)
    public List<Recommandation> recommander(@RequestParam String apprenantId,
                                            @RequestParam(required = false) Langue langue) {
        // Appel synchrone vers analysis ; si analysis est arrete -> repli sur la copie locale
        List<ErreurDto> erreurs = analysisClient.erreursApprenant(apprenantId);
        List<SujetOral> sujets = sujetRepository.findAll();
        return erreurs.stream()
                .filter(e -> langue == null || e.langue() == langue)
                .sorted(Comparator.comparingInt(ErreurDto::occurrences).reversed())
                .flatMap(e -> sujets.stream()
                        .filter(s -> s.getLangue() == e.langue()
                                && s.getCompetencesCiblees().contains(e.typeErreur()))
                        .map(s -> new Recommandation(e.typeErreur(), e.occurrences(), s)))
                .limit(5)
                .toList();
    }
}
