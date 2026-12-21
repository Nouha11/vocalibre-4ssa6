package tn.esprit.speakup.exam.exception;

// règle métier non respectée (409)
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
