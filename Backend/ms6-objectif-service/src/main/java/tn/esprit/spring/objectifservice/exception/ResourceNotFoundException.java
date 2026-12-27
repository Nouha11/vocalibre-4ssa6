package tn.esprit.spring.objectifservice.exception;

/** Ressource introuvable (locale ou chez un service distant) : 404 Not Found. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
