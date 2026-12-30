package tn.esprit.spring.contentservice.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.entity.enums.TypeTache;
import tn.esprit.spring.contentservice.repository.ParcoursRepository;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/sujets")
@RequiredArgsConstructor
@Tag(name = "Sujets d'oral", description = "Banque de sujets FR/EN, niveaux B1 a C2")
public class SujetOralController {

    private final SujetOralRepository repository;
    private final ParcoursRepository parcoursRepository;

    @GetMapping
    @Operation(summary = "Rechercher des sujets (filtres optionnels)")
    @ApiResponse(responseCode = "200", description = "Sujets trouves")
    public List<SujetOral> rechercher(@RequestParam(required = false) Langue langue,
                                      @RequestParam(required = false) NiveauCECRL niveau,
                                      @RequestParam(required = false) TypeTache type) {
        return repository.findAll().stream()
                .filter(s -> langue == null || s.getLangue() == langue)
                .filter(s -> niveau == null || s.getNiveau() == niveau)
                .filter(s -> type == null || s.getTypeTache() == type)
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un sujet (appele par recording-service)")
    @ApiResponse(responseCode = "200", description = "Sujet trouve")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    public SujetOral trouver(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sujet " + id + " introuvable"));
    }

    @GetMapping("/aleatoire")
    @Operation(summary = "Tirer un sujet au sort avec ses relances (appele par exam-service)")
    @ApiResponse(responseCode = "200", description = "Sujet tire au sort")
    @ApiResponse(responseCode = "400", description = "Critere invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Aucun sujet pour ces criteres", content = @Content)
    public SujetOral aleatoire(@RequestParam(required = false) Langue langue,
                               @RequestParam(required = false) NiveauCECRL niveau,
                               @RequestParam(required = false) TypeTache type) {
        List<SujetOral> candidats = rechercher(langue, niveau, type);
        if (candidats.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun sujet ne correspond a ces criteres");
        }
        return candidats.get(ThreadLocalRandom.current().nextInt(candidats.size()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un sujet (role FORMATEUR a partir de S8)")
    @ApiResponse(responseCode = "201", description = "Sujet cree")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide", content = @Content)
    public SujetOral creer(@Valid @RequestBody SujetOral sujet) {
        sujet.setId(null);
        return repository.save(sujet);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sujet")
    @ApiResponse(responseCode = "200", description = "Sujet modifie")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    public SujetOral modifier(@PathVariable Long id, @Valid @RequestBody SujetOral sujet) {
        trouver(id); // 404 si le sujet n'existe pas
        sujet.setId(id);
        return repository.save(sujet);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un sujet (409 s'il est utilise dans un parcours)")
    @ApiResponse(responseCode = "204", description = "Sujet supprime")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Sujet utilise dans un parcours", content = @Content)
    public void supprimer(@PathVariable Long id) {
        SujetOral sujet = trouver(id);
        boolean utilise = parcoursRepository.findAll().stream()
                .flatMap(p -> p.getSujets().stream())
                .anyMatch(s -> s.getId().equals(id));
        if (utilise) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sujet " + id + " utilise dans un parcours");
        }
        repository.delete(sujet);
    }
}
