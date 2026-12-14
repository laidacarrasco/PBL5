package com.hemonet.center.validation;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import tools.jackson.databind.JsonNode;

/**
 * Valida documentos JSON contra los esquemas de la carpeta /contracts,
 * que se empaquetan dentro del jar en el directorio "contracts".
 */
@Component
public class JsonSchemaValidator {

    private final SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);

    /** Devuelve la lista de errores; vacía si el documento es válido. */
    public List<String> validate(String schemaPath, JsonNode document) {
        return load(schemaPath).validate(document).stream()
                .map(Error::getMessage)
                .toList();
    }

    private Schema load(String schemaPath) {
        try (InputStream in = new ClassPathResource("contracts/" + schemaPath).getInputStream()) {
            return registry.getSchema(in);
        } catch (IOException e) {
            throw new UncheckedIOException("No se encuentra el esquema " + schemaPath, e);
        }
    }
}
