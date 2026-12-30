package tn.esprit.spring.objectifservice.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- Erreurs distantes (OpenFeign vers certification-service / content-service) ----------

    // Ressource introuvable chez le service appele
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> distantIntrouvable(FeignException.NotFound e) {
        return corps(HttpStatus.NOT_FOUND, "Ressource introuvable dans " + service(e));
    }

    // Reponse JSON illisible pour le DTO
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> decode(DecodeException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Reponse illisible de " + service(e));
    }

    // Service arrete ou absent d'Eureka (et toute autre erreur distante)
    @ExceptionHandler({RetryableException.class, FeignException.class})
    public ResponseEntity<Map<String, Object>> indisponible(FeignException e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, service(e) + " indisponible");
    }

    // ---------- Regles metier et requete recue ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> introuvable(ResourceNotFoundException e) {
        return corps(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // Objectif d'un autre apprenant
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> interdit(AccessDeniedException e) {
        return corps(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> conflit(ConflictException e) {
        return corps(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> requeteInvalide(BadRequestException e) {
        return corps(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Requete invalide");
        return corps(HttpStatus.BAD_REQUEST, detail);
    }

    // JSON mal forme, date ou valeur d'enum inconnue (ex. certification = "XX")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonIllisible(HttpMessageNotReadableException e) {
        return corps(HttpStatus.BAD_REQUEST, "Corps de requete invalide (JSON, date ou valeur d'enum)");
    }

    /** Nom du service appele, lu dans l'URL Feign (ex. http://certification-service/api/regles). */
    private String service(FeignException e) {
        if (e.request() != null && e.request().url() != null) {
            String url = e.request().url().replaceFirst("^https?://", "");
            int slash = url.indexOf('/');
            return slash > 0 ? url.substring(0, slash) : url;
        }
        return "le service distant";
    }

    private ResponseEntity<Map<String, Object>> corps(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", statut.value(),
                "error", statut.getReasonPhrase(),
                "message", message));
    }
}
