package tn.esprit.speakup.exam.exception;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- Erreurs venant de content-service (OpenFeign) ----------

    // content-service répond 404 : aucun sujet pour ces critères
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> notFound(FeignException.NotFound e) {
        return corps(HttpStatus.NOT_FOUND, "Aucun sujet disponible pour ces critères");
    }

    // content-service répond 400 : valeur invalide (ex. niveau=Z9)
    @ExceptionHandler(FeignException.BadRequest.class)
    public ResponseEntity<Map<String, Object>> badRequestDistant(FeignException.BadRequest e) {
        return corps(HttpStatus.BAD_REQUEST, "Critères de sujet invalides");
    }

    // content-service arrêté (connexion refusée) ou absent d'Eureka
    @ExceptionHandler({RetryableException.class, FeignException.ServiceUnavailable.class})
    public ResponseEntity<Map<String, Object>> indisponible(Exception e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, "content-service indisponible");
    }

    // JSON de content-service illisible pour le DTO
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> decode(DecodeException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Réponse de content-service illisible");
    }

    // toute autre erreur distante (ex. 500 chez content-service)
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> autreErreurFeign(FeignException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Erreur inattendue de content-service");
    }

    // ---------- Erreurs métier de exam-service ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> introuvable(ResourceNotFoundException e) {
        return corps(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // ex. correction manquante ou pas encore VALIDEE
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> conflit(ConflictException e) {
        return corps(HttpStatus.CONFLICT, e.getMessage());
    }

    // ex. feedback-service arrêté
    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<Map<String, Object>> serviceArrete(ServiceIndisponibleException e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    // ---------- Erreurs de la requête reçue par exam-service ----------

    // @Valid : champ manquant (apprenantId vide, langue null...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Requête invalide");
        return corps(HttpStatus.BAD_REQUEST, detail);
    }

    // JSON mal formé ou enum inconnu (ex. langue = "XX")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonIllisible(HttpMessageNotReadableException e) {
        return corps(HttpStatus.BAD_REQUEST, "Corps de requête invalide (JSON ou valeur d'enum)");
    }

    // ---------- Format commun ----------

    private ResponseEntity<Map<String, Object>> corps(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", statut.value(),
                "error", statut.getReasonPhrase(),
                "message", message));
    }
}