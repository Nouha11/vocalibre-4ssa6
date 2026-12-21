package tn.esprit.speakup.exam.exception;

// service distant arrêté (503)
public class ServiceIndisponibleException extends RuntimeException {
    public ServiceIndisponibleException(String message) {
        super(message);
    }
}
