package tn.esprit.spring.contentservice.exception;

/** Regle metier violee par l'etat des donnees : 409 Conflict. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
