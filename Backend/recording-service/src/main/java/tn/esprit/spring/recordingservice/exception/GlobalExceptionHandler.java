package tn.esprit.spring.recordingservice.exception;

import feign.FeignException;
import feign.RetryableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Sujet introuvable chez content-service
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> sujetIntrouvable(FeignException.NotFound e) {
        return corps(HttpStatus.NOT_FOUND, "Sujet introuvable dans content-service");
    }

    // content-service arrete ou absent d'Eureka (et toute autre erreur distante)
    @ExceptionHandler({RetryableException.class, FeignException.class})
    public ResponseEntity<Map<String, Object>> indisponible(Exception e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, "content-service indisponible");
    }

    // Requete refusee par recording-service (ex. champ obligatoire manquant)
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> statut(ResponseStatusException e) {
        return corps(HttpStatus.valueOf(e.getStatusCode().value()), e.getReason());
    }

    private ResponseEntity<Map<String, Object>> corps(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", statut.value(),
                "error", statut.getReasonPhrase(),
                "message", message == null ? "" : message));
    }
}
