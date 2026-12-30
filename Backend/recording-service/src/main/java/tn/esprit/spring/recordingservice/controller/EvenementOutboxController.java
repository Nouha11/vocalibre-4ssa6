
package tn.esprit.spring.recordingservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tn.esprit.spring.recordingservice.entity.EvenementOutbox;
import tn.esprit.spring.recordingservice.entity.enums.StatutEvenement;
import tn.esprit.spring.recordingservice.service.EvenementOutboxService;

import java.util.List;

@RestController
@Tag(name = "Outbox", description = "Evenements envoyes a RabbitMQ (ADMIN)")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Jeton absent ou expire", content = @Content),
        @ApiResponse(responseCode = "403", description = "Role insuffisant", content = @Content)
})
@RequestMapping("/api/outbox")
@RequiredArgsConstructor
public class EvenementOutboxController {

    private final EvenementOutboxService evenementOutboxService;

    // 1. Récupérer tous les événements
    @Operation(summary = "Récupérer tous les événements")
    @ApiResponse(responseCode = "200", description = "Liste des evenements")
    @GetMapping
    public ResponseEntity<List<EvenementOutbox>> recupererTous() {

        return ResponseEntity.ok(
                evenementOutboxService.recupererTous()
        );
    }

    // 2. Récupérer un événement par son ID
    @Operation(summary = "Récupérer un événement par son ID")
    @ApiResponse(responseCode = "200", description = "Evenement trouve")
    @ApiResponse(responseCode = "404", description = "Evenement introuvable", content = @Content)
    @GetMapping("/{id}")
    public ResponseEntity<EvenementOutbox> recupererParId(
            @PathVariable Long id) {

        return evenementOutboxService.recupererParId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 3. Récupérer les événements selon leur statut
    @Operation(summary = "Récupérer les événements selon leur statut")
    @ApiResponse(responseCode = "200", description = "Evenements avec ce statut")
    @ApiResponse(responseCode = "400", description = "Statut inconnu", content = @Content)
    @GetMapping("/statut/{statut}")
    public ResponseEntity<List<EvenementOutbox>> recupererParStatut(
            @PathVariable StatutEvenement statut) {

        return ResponseEntity.ok(
                evenementOutboxService.recupererParStatut(statut)
        );
    }

    // 4. Récupérer les événements en attente
    @Operation(summary = "Récupérer les événements en attente")
    @ApiResponse(responseCode = "200", description = "Evenements en attente")
    @GetMapping("/pending")
    public ResponseEntity<List<EvenementOutbox>> recupererEnAttente() {

        return ResponseEntity.ok(
                evenementOutboxService.recupererEvenementsEnAttente()
        );
    }

    // 5. Marquer un événement comme publié
    @Operation(summary = "Marquer un événement comme publié")
    @ApiResponse(responseCode = "200", description = "Evenement marque comme publie")
    @ApiResponse(responseCode = "404", description = "Evenement introuvable", content = @Content)
    @PutMapping("/{id}/publier")
    public ResponseEntity<EvenementOutbox> marquerCommePublie(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                evenementOutboxService.marquerCommePublie(id)
        );
    }
}
