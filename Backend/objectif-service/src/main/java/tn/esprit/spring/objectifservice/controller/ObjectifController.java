package tn.esprit.spring.objectifservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.objectifservice.dto.ObjectifDetail;
import tn.esprit.spring.objectifservice.dto.ObjectifRequest;
import tn.esprit.spring.objectifservice.dto.ObjectifUpdateRequest;
import tn.esprit.spring.objectifservice.entity.ObjectifCertification;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.service.ObjectifService;

import java.util.List;

@RestController
@RequestMapping("/api/objectifs")
@RequiredArgsConstructor
@Tag(name = "Objectifs", description = "Objectifs de certification des apprenants")
public class ObjectifController {

    private final ObjectifService service;

    @GetMapping
    @Operation(summary = "Lister les objectifs (un apprenant ne recoit que les siens)")
    @ApiResponse(responseCode = "200", description = "Liste des objectifs")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Objectif d'un autre apprenant")
    public List<ObjectifCertification> lister(@RequestParam(required = false) String apprenantId,
                                              @RequestParam(required = false) Certification certification) {
        return service.lister(apprenantId, certification);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Un objectif enrichi avec sa regle et son parcours (2 appels Feign)")
    @ApiResponse(responseCode = "200", description = "Objectif trouve")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Objectif d'un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Objectif, regle ou parcours introuvable")
    @ApiResponse(responseCode = "503", description = "certification-service ou content-service indisponible")
    public ObjectifDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @Operation(summary = "Fixer un objectif de certification (regles 1 a 5)")
    @ApiResponse(responseCode = "201", description = "Objectif cree")
    @ApiResponse(responseCode = "400", description = "Langue incoherente, date passee ou champ manquant")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Objectif d'un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Aucune regle ou aucun parcours pour ce niveau")
    @ApiResponse(responseCode = "409", description = "Un objectif est deja en cours pour cette certification")
    @ApiResponse(responseCode = "503", description = "certification-service ou content-service indisponible")
    public ResponseEntity<ObjectifCertification> creer(@Valid @RequestBody ObjectifRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier la date d'examen ou le statut")
    @ApiResponse(responseCode = "200", description = "Objectif modifie")
    @ApiResponse(responseCode = "400", description = "Date passee ou JSON illisible")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Objectif d'un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Objectif introuvable")
    public ObjectifCertification modifier(@PathVariable Long id, @RequestBody ObjectifUpdateRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un objectif")
    @ApiResponse(responseCode = "204", description = "Objectif supprime")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Objectif d'un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Objectif introuvable")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
