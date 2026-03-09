package com.graphql.framework.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphql.framework.core.GraphQLResponse;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Parses and provides access to GraphQL error responses.
 * Supports the standard GraphQL error format.
 *
 * <pre>{@code
 * GraphQLErrorParser parser = GraphQLErrorParser.from(response);
 * if (parser.hasErrors()) {
 *     List<ErrorDetail> errors = parser.getErrors();
 *     String firstMessage = parser.getFirstErrorMessage();
 *     String errorCode = parser.getFirstErrorExtension("code");
 * }
 * }</pre>
 */
public class GraphQLErrorParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final List<ErrorDetail> errors;

    private GraphQLErrorParser(List<ErrorDetail> errors) {
        this.errors = errors;
    }

    /**
     * Creates a parser from a GraphQLResponse.
     */
    public static GraphQLErrorParser from(GraphQLResponse response) {
        List<GraphQLResponse.GraphQLError> gqlErrors = response.getErrors();
        List<ErrorDetail> details = gqlErrors.stream()
                .map(e -> new ErrorDetail(
                        e.getMessage(),
                        e.getLocations(),
                        e.getPath(),
                        e.getExtensions()))
                .collect(Collectors.toList());
        return new GraphQLErrorParser(details);
    }

    /**
     * Creates a parser from a raw JSON response string.
     */
    public static GraphQLErrorParser fromJson(String json) {
        try {
            JsonNode root = MAPPER.readTree(json);
            JsonNode errorsNode = root.get("errors");
            if (errorsNode == null || !errorsNode.isArray()) {
                return new GraphQLErrorParser(Collections.emptyList());
            }
            List<ErrorDetail> details = StreamSupport.stream(errorsNode.spliterator(), false)
                    .map(ErrorDetail::fromJsonNode)
                    .collect(Collectors.toList());
            return new GraphQLErrorParser(details);
        } catch (Exception e) {
            return new GraphQLErrorParser(Collections.emptyList());
        }
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public int getErrorCount() {
        return errors.size();
    }

    public List<ErrorDetail> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public String getFirstErrorMessage() {
        return errors.isEmpty() ? null : errors.get(0).getMessage();
    }

    /**
     * Gets an extension value from the first error.
     */
    public String getFirstErrorExtension(String key) {
        if (errors.isEmpty() || errors.get(0).getExtensions() == null) {
            return null;
        }
        Object value = errors.get(0).getExtensions().get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * Returns all error messages as a list.
     */
    public List<String> getAllErrorMessages() {
        return errors.stream()
                .map(ErrorDetail::getMessage)
                .collect(Collectors.toList());
    }

    // --- Error Detail Model ---

    /**
     * Represents a single GraphQL error with its details.
     */
    public static class ErrorDetail {
        private final String message;
        private final List<Map<String, Object>> locations;
        private final List<Object> path;
        private final Map<String, Object> extensions;

        public ErrorDetail(String message, List<Map<String, Object>> locations,
                           List<Object> path, Map<String, Object> extensions) {
            this.message = message;
            this.locations = locations;
            this.path = path;
            this.extensions = extensions;
        }

        @SuppressWarnings("unchecked")
        public static ErrorDetail fromJsonNode(JsonNode node) {
            try {
                String message = node.has("message") ? node.get("message").asText() : null;
                List<Map<String, Object>> locations = node.has("locations")
                        ? MAPPER.convertValue(node.get("locations"),
                            MAPPER.getTypeFactory().constructCollectionType(List.class, Map.class))
                        : null;
                List<Object> path = node.has("path")
                        ? MAPPER.convertValue(node.get("path"),
                            MAPPER.getTypeFactory().constructCollectionType(List.class, Object.class))
                        : null;
                Map<String, Object> extensions = node.has("extensions")
                        ? MAPPER.convertValue(node.get("extensions"), Map.class)
                        : null;
                return new ErrorDetail(message, locations, path, extensions);
            } catch (Exception e) {
                return new ErrorDetail(node.toString(), null, null, null);
            }
        }

        public String getMessage() { return message; }
        public List<Map<String, Object>> getLocations() { return locations; }
        public List<Object> getPath() { return path; }
        public Map<String, Object> getExtensions() { return extensions; }

        @Override
        public String toString() {
            return "ErrorDetail{message='" + message + "'}";
        }
    }
}
