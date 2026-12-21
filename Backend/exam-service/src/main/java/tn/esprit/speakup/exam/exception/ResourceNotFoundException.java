package tn.esprit.speakup.exam.exception;

// introuvable (404)
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
