package tn.esprit.speakup.feedback.exception;

/** Ressource locale introuvable : 404 Not Found. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
