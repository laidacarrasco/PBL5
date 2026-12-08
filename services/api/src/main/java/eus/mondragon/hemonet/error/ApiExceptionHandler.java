package eus.mondragon.hemonet.error;

import eus.mondragon.hemonet.validation.SchemaValidationException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, List<ErrorDetail>> handleSchemaValidation(SchemaValidationException ex) {
        return Map.of("details", ex.getDetails());
    }
}
