package tn.esprit.spring.contentservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.Map;

/** Erreurs renvoyees en JSON court : statut + message, jamais de trace Java. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> introuvable(ResourceNotFoundException e) {
        return corps(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> requeteInvalide(BadRequestException e) {
        return corps(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> conflit(ConflictException e) {
        return corps(HttpStatus.CONFLICT, e.getMessage());
    }

    /** 403 : mauvais role (@PreAuthorize) ou donnees d'un autre apprenant. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> interdit(AccessDeniedException e) {
        return corps(HttpStatus.FORBIDDEN, e.getMessage());
    }

    /** 400 : un champ du corps ne respecte pas @NotBlank, @NotNull ou @Min. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Requete invalide");
        return corps(HttpStatus.BAD_REQUEST, detail);
    }

    /** 400 : JSON mal forme ou valeur d'enum inconnue dans le corps, ex. "niveau": "Z2". */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonIllisible(HttpMessageNotReadableException e) {
        return corps(HttpStatus.BAD_REQUEST, "Corps de requete invalide (JSON ou valeur d'enum)");
    }

    /** 400 : valeur invalide dans l'URL, ex. niveau=Z2 ou id non numerique. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> parametre(MethodArgumentTypeMismatchException e) {
        return corps(HttpStatus.BAD_REQUEST, "Valeur invalide pour le parametre " + e.getName());
    }

    private ResponseEntity<Map<String, Object>> corps(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", statut.value(),
                "error", statut.getReasonPhrase(),
                "message", message == null ? "" : message));
    }
}
