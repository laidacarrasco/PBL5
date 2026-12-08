package eus.mondragon.hemonet.common;

/** The requested resource does not exist. Mapped to 404 by ApiExceptionHandler. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
