package eus.mondragon.hemonet.common;

/** The operation is not allowed in the current state of the resource. Mapped to 409 by ApiExceptionHandler. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
