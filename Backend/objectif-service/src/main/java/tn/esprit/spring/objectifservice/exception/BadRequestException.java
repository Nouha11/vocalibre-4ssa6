package tn.esprit.spring.objectifservice.exception;

/** Donnee de la requete invalide : 400 Bad Request. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
