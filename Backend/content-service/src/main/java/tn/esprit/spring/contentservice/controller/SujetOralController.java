package tn.esprit.spring.contentservice.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.entity.enums.TypeTache;
import tn.esprit.spring.contentservice.service.SujetOralService;

import java.net.URI;
import java.util.List;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/sujets")
@RequiredArgsConstructor
@Tag(name = "Sujets d'oral", description = "Banque de sujets FR/EN, niveaux B1 a C2")
public class SujetOralController {

    private final SujetOralService service;

    @GetMapping
    @Operation(summary = "Rechercher des sujets (filtres optionnels)")
    @ApiResponse(responseCode = "200", description = "Sujets trouves")
    public List<SujetOral> rechercher(@RequestParam(required = false) Langue langue,
                                      @RequestParam(required = false) NiveauCECRL niveau,
                                      @RequestParam(required = false) TypeTache type) {
        return service.rechercher(langue, niveau, type);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un sujet (appele par recording-service)")
    @ApiResponse(responseCode = "200", description = "Sujet trouve")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    public SujetOral trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/aleatoire")
    @Operation(summary = "Tirer un sujet au sort avec ses relances (appele par exam-service)")
    @ApiResponse(responseCode = "200", description = "Sujet tire au sort")
    @ApiResponse(responseCode = "400", description = "Critere invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Aucun sujet pour ces criteres", content = @Content)
    public SujetOral aleatoire(@RequestParam(required = false) Langue langue,
                               @RequestParam(required = false) NiveauCECRL niveau,
                               @RequestParam(required = false) TypeTache type) {
        return service.tirerAuSort(langue, niveau, type);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Creer un sujet (FORMATEUR ou ADMIN)")
    @ApiResponse(responseCode = "201", description = "Sujet cree")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide", content = @Content)
    public ResponseEntity<SujetOral> creer(@Valid @RequestBody SujetOral sujet) {
        SujetOral cree = service.creer(sujet);
        return ResponseEntity.created(URI.create("/api/sujets/" + cree.getId())).body(cree);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Modifier un sujet")
    @ApiResponse(responseCode = "200", description = "Sujet modifie")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    public SujetOral modifier(@PathVariable Long id, @Valid @RequestBody SujetOral sujet) {
        return service.modifier(id, sujet);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un sujet (409 s'il est utilise dans un parcours)")
    @ApiResponse(responseCode = "204", description = "Sujet supprime")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Sujet utilise dans un parcours", content = @Content)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
