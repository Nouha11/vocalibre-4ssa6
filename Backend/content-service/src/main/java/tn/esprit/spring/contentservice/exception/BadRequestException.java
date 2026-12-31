package tn.esprit.spring.contentservice.exception;

/** Requete incoherente avec une regle metier : 400 Bad Request. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
