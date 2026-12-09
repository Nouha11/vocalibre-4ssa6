package tn.esprit.speakup.feedback.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.speakup.feedback.dto.CorrectionDetail;
import tn.esprit.speakup.feedback.dto.CorrectionRequest;
import tn.esprit.speakup.feedback.dto.CorrectionUpdateRequest;
import tn.esprit.speakup.feedback.entity.Correction;
import tn.esprit.speakup.feedback.service.CorrectionService;

import java.util.List;

@RestController
@RequestMapping("/api/corrections")
@RequiredArgsConstructor
@Tag(name = "Corrections", description = "Correction des enregistrements par le formateur")
public class CorrectionController {

    private final CorrectionService service;

    @GetMapping
    @Operation(summary = "Lister les corrections (filtres facultatifs enregistrementId, formateurId)")
    public List<Correction> lister(@RequestParam(required = false) Long enregistrementId,
                                   @RequestParam(required = false) String formateurId) {
        return service.lister(enregistrementId, formateurId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Une correction enrichie avec son enregistrement (appel Feign vers recording-service)")
    @ApiResponse(responseCode = "200", description = "Correction trouvee")
    @ApiResponse(responseCode = "404", description = "Correction ou enregistrement introuvable")
    @ApiResponse(responseCode = "503", description = "recording-service indisponible")
    public CorrectionDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @Operation(summary = "Corriger un enregistrement (regles 1 a 4)")
    @ApiResponse(responseCode = "201", description = "Correction creee")
    @ApiResponse(responseCode = "400", description = "Note hors [0;20], date future ou champ manquant")
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable")
    @ApiResponse(responseCode = "409", description = "Enregistrement non analyse ou deja corrige par ce formateur")
    @ApiResponse(responseCode = "503", description = "recording-service indisponible")
    public ResponseEntity<Correction> creer(@Valid @RequestBody CorrectionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(req));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier les notes, le commentaire, la date ou le statut")
    public Correction modifier(@PathVariable Long id, @Valid @RequestBody CorrectionUpdateRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une correction")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
