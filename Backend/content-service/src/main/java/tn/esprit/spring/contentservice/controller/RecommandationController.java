package tn.esprit.spring.contentservice.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import tn.esprit.spring.contentservice.dto.Recommandation;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.service.RecommandationService;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Recommandations d'un autre apprenant", content = @Content)
})
@RequestMapping("/api/recommandations")
@RequiredArgsConstructor
@Tag(name = "Recommandations", description = "Sujets cibles sur les erreurs recurrentes, calcules a la demande")
public class RecommandationController {

    private final RecommandationService service;

    @GetMapping
    @Operation(summary = "Sujets recommandes : erreurs frequentes (analysis-service, repli ProfilErreurs) x competencesCiblees")
    @ApiResponse(responseCode = "200", description = "Sujets recommandes")
    @ApiResponse(responseCode = "400", description = "apprenantId manquant", content = @Content)
    public List<Recommandation> recommander(@RequestParam String apprenantId,
                                            @RequestParam(required = false) Langue langue) {
        return service.recommander(apprenantId, langue);
    }
}
