package com.graphql.framework.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Set;

import org.testng.Assert;

/**
 * Validates JSON response bodies against JSON Schema definitions.
 *
 * <pre>{@code
 * JsonSchemaValidator.validate(responseBody, "schemas/userResponse.json");
 * }</pre>
 */
public final class JsonSchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(JsonSchemaValidator.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JsonSchemaFactory SCHEMA_FACTORY =
            JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);

    private JsonSchemaValidator() {
        // utility class
    }

    /**
     * Validates a JSON string against a schema file on the classpath.
     *
     * @param jsonBody       the JSON string to validate
     * @param schemaResource the classpath path to the JSON schema file
     * @throws AssertionError if validation fails
     */

    public static void validate(String jsonBody, String schemaResource) {
        try {
            InputStream schemaStream = JsonSchemaValidator.class.getClassLoader()
                    .getResourceAsStream(schemaResource);
            if (schemaStream == null) {
                throw new RuntimeException("JSON schema file not found: " + schemaResource);
            }

            JsonSchema schema = SCHEMA_FACTORY.getSchema(schemaStream);
            JsonNode jsonNode = MAPPER.readTree(jsonBody);

            Set<ValidationMessage> errors = schema.validate(jsonNode);

            if (!errors.isEmpty()) {
                StringBuilder sb = new StringBuilder("JSON Schema validation failed:\n");
                for (ValidationMessage error : errors) {
                    sb.append("  - ").append(error.getMessage()).append("\n");
                }
                log.error(sb.toString());
                Assert.assertTrue(errors.isEmpty(), sb.toString());
            }

            log.info("JSON schema validation passed for: {}", schemaResource);
        } catch (AssertionError e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("JSON schema validation error", e);
        }
    }

    /**
     * Validates a JSON string against a schema provided as a string.
     *
     * @param jsonBody     the JSON string to validate
     * @param schemaString the JSON schema definition as a string
     * @throws AssertionError if validation fails
     */
    public static void validateWithSchemaString(String jsonBody, String schemaString) {
        try {
            JsonSchema schema = SCHEMA_FACTORY.getSchema(schemaString);
            JsonNode jsonNode = MAPPER.readTree(jsonBody);

            Set<ValidationMessage> errors = schema.validate(jsonNode);
            if (!errors.isEmpty()) {
                StringBuilder sb = new StringBuilder("JSON Schema validation failed:\n");
                for (ValidationMessage error : errors) {
                    sb.append("  - ").append(error.getMessage()).append("\n");
                }
                Assert.assertTrue(errors.isEmpty(), sb.toString());
            }
        } catch (AssertionError e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("JSON schema validation error", e);
        }
    }
}
