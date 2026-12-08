package eus.mondragon.hemonet.validation;

import eus.mondragon.hemonet.error.ErrorDetail;
import java.util.List;

/** The request body is valid JSON but does not match its JSON Schema. */
public class SchemaValidationException extends RuntimeException {

    private final transient List<ErrorDetail> details;

    public SchemaValidationException(List<ErrorDetail> details) {
        super("Request body does not match the JSON Schema");
        this.details = List.copyOf(details);
    }

    public List<ErrorDetail> getDetails() { return details; }
}
