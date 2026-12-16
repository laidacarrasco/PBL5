package com.hemonet.center.exception;

import java.util.List;

/** El cuerpo recibido no cumple el contrato (JSON Schema o Bean Validation). */
public class InvalidRequestException extends RuntimeException {

    private final List<String> details;

    public InvalidRequestException(List<String> details) {
        super("La solicitud no cumple el contrato");
        this.details = details;
    }

    public List<String> getDetails() {
        return details;
    }
}
