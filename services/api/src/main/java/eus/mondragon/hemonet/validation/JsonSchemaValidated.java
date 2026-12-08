package eus.mondragon.hemonet.validation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a request body DTO whose raw JSON must match a JSON Schema before it is deserialized. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface JsonSchemaValidated {

    /** Classpath location of the schema, e.g. {@code schemas/blood_unit.schema.json}. */
    String value();
}
