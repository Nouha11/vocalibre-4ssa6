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
import tn.esprit.spring.contentservice.dto.ParcoursRequest;
import tn.esprit.spring.contentservice.entity.Parcours;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.contentservice.service.ParcoursService;

import java.net.URI;
import java.util.List;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/parcours")
@RequiredArgsConstructor
@Tag(name = "Parcours", description = "Suites ordonnees de sujets creees par les formateurs")
public class ParcoursController {

    private final ParcoursService service;

    @GetMapping
    @Operation(summary = "Lister les parcours (filtres optionnels)")
    @ApiResponse(responseCode = "200", description = "Parcours trouves")
    public List<Parcours> lister(@RequestParam(required = false) Langue langue,
                                 @RequestParam(required = false) NiveauCECRL niveau) {
        return service.lister(langue, niveau);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un parcours et ses sujets dans l'ordre (appele par objectif-service)")
    @ApiResponse(responseCode = "200", description = "Parcours trouve")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable", content = @Content)
    public Parcours trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Creer un parcours (FORMATEUR ou ADMIN)")
    @ApiResponse(responseCode = "201", description = "Parcours cree")
    @ApiResponse(responseCode = "400", description = "Champ manquant, sujet inexistant ou d'une autre langue", content = @Content)
    public ResponseEntity<Parcours> creer(@Valid @RequestBody ParcoursRequest req) {
        Parcours cree = service.creer(req);
        return ResponseEntity.created(URI.create("/api/parcours/" + cree.getId())).body(cree);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Modifier un parcours (FORMATEUR ou ADMIN)")
    @ApiResponse(responseCode = "200", description = "Parcours modifie")
    @ApiResponse(responseCode = "400", description = "Champ manquant, sujet inexistant ou d'une autre langue", content = @Content)
    @ApiResponse(responseCode = "404", description = "Parcours introuvable", content = @Content)
    public Parcours modifier(@PathVariable Long id, @Valid @RequestBody ParcoursRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un parcours (ses sujets restent dans la banque)")
    @ApiResponse(responseCode = "204", description = "Parcours supprime")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable", content = @Content)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
