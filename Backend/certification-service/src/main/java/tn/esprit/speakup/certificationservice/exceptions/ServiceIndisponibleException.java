package tn.esprit.speakup.certificationservice.exceptions;

/**
 * Exception levée lorsqu'un microservice distant (ex. exam-service) est injoignable.
 */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }

    public ServiceIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
