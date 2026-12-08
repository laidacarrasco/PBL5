package eus.mondragon.hemonet.validation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SchemaValidatorsConfig;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import eus.mondragon.hemonet.error.ErrorDetail;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/**
 * Validates the raw JSON of every {@link JsonSchemaValidated} body before Jackson turns it into a DTO.
 * It has to run on the raw JSON: after deserialization, extra fields are already lost.
 * Bean Validation ({@code @Valid}) still runs afterwards for rules the schemas do not express.
 */
@ControllerAdvice
public class JsonSchemaRequestBodyAdvice extends RequestBodyAdviceAdapter {

    private final ObjectMapper objectMapper;
    private final JsonSchemaFactory schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
    private final SchemaValidatorsConfig config = SchemaValidatorsConfig.builder()
            .formatAssertionsEnabled(true) // in draft 2020-12 "format" is only informative by default
            .locale(Locale.ENGLISH)
            .build();
    private final Map<String, JsonSchema> schemas = new ConcurrentHashMap<>();

    public JsonSchemaRequestBodyAdvice(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(MethodParameter parameter, Type targetType,
                            Class<? extends HttpMessageConverter<?>> converterType) {
        return parameter.getParameterType().isAnnotationPresent(JsonSchemaValidated.class);
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage message, MethodParameter parameter, Type targetType,
                                           Class<? extends HttpMessageConverter<?>> converterType) throws IOException {
        byte[] body = message.getBody().readAllBytes();
        String location = parameter.getParameterType().getAnnotation(JsonSchemaValidated.class).value();
        validate(body, schemas.computeIfAbsent(location, this::loadSchema));
        return new BufferedInputMessage(message.getHeaders(), body);
    }

    private void validate(byte[] body, JsonSchema schema) throws IOException {
        JsonNode json;
        try {
            json = objectMapper.readTree(body);
        } catch (JsonProcessingException e) {
            return; // malformed JSON: the message converter will fail on it and report it
        }
        List<ErrorDetail> details = schema.validate(json).stream()
                .map(JsonSchemaRequestBodyAdvice::toDetail)
                .sorted(Comparator.comparing(ErrorDetail::field))
                .toList();
        if (!details.isEmpty()) {
            throw new SchemaValidationException(details);
        }
    }

    private static ErrorDetail toDetail(ValidationMessage message) {
        List<String> path = new ArrayList<>();
        for (int i = 0; i < message.getInstanceLocation().getNameCount(); i++) {
            path.add(message.getInstanceLocation().getName(i));
        }
        // "required" and "additionalProperties" point at the parent object and name the field separately
        if (message.getProperty() != null) {
            path.add(message.getProperty());
        }
        return new ErrorDetail(String.join(".", path), message.getError());
    }

    private JsonSchema loadSchema(String location) {
        try (InputStream in = new ClassPathResource(location).getInputStream()) {
            return schemaFactory.getSchema(in, config);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load JSON Schema " + location, e);
        }
    }

    /** The original body stream can only be read once, so the converter gets this copy. */
    private record BufferedInputMessage(HttpHeaders headers, byte[] content) implements HttpInputMessage {
        @Override
        public HttpHeaders getHeaders() { return headers; }

        @Override
        public InputStream getBody() { return new ByteArrayInputStream(content); }
    }
}
