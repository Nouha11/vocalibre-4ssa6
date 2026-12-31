package tn.esprit.speakup.feedback.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- Erreurs distantes (appels OpenFeign vers recording-service) ----------

    // Enregistrement introuvable chez recording-service
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> distantIntrouvable(FeignException.NotFound e) {
        return corps(HttpStatus.NOT_FOUND, "Enregistrement introuvable dans recording-service");
    }

    // Reponse JSON illisible pour le DTO
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> decode(DecodeException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Reponse de recording-service illisible");
    }

    // Service arrete ou absent d'Eureka (et toute autre erreur distante)
    @ExceptionHandler({RetryableException.class, FeignException.class})
    public ResponseEntity<Map<String, Object>> indisponible(Exception e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, "recording-service indisponible");
    }

    // ---------- Regles metier et requete recue ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> introuvable(ResourceNotFoundException e) {
        return corps(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> conflit(ConflictException e) {
        return corps(HttpStatus.CONFLICT, e.getMessage());
    }

    // Mauvais role, ou enregistrement dans une autre langue que celle du formateur
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> interdit(AccessDeniedException e) {
        return corps(HttpStatus.FORBIDDEN, e.getMessage());
    }

    // Contrainte d'unicite (enregistrementId) en cas de requetes simultanees
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> unicite(DataIntegrityViolationException e) {
        return corps(HttpStatus.CONFLICT, "Cet enregistrement a deja ete corrige");
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> requeteInvalide(BadRequestException e) {
        return corps(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // @Valid : champ manquant, note hors [0;20]...
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Requete invalide");
        return corps(HttpStatus.BAD_REQUEST, detail);
    }

    // JSON mal forme, date ou statut illisible
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonIllisible(HttpMessageNotReadableException e) {
        return corps(HttpStatus.BAD_REQUEST, "Corps de requete invalide (JSON, date ou statut)");
    }

    private ResponseEntity<Map<String, Object>> corps(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", statut.value(),
                "error", statut.getReasonPhrase(),
                "message", message));
    }
}
