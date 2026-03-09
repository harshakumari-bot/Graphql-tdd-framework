package com.graphql.framework.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.response.Response;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Wraps a Rest Assured {@link Response} to provide GraphQL-specific access
 * methods for data extraction, error parsing, and response metadata.
 *
 * <pre>{@code
 * GraphQLResponse response = client.executeQuery("getUser.graphql", vars);
 * String name = response.getField("data.user.name");
 * List<GraphQLResponse.GraphQLError> errors = response.getErrors();
 * long time = response.getResponseTimeMs();
 * }</pre>
 */
public class GraphQLResponse {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Response rawResponse;
    private final String responseBody;
    private final JsonNode rootNode;
    private final long responseTimeMs;

    public GraphQLResponse(Response rawResponse) {
        this.rawResponse = rawResponse;
        this.responseBody = rawResponse.getBody().asString();
        this.responseTimeMs = rawResponse.getTime();
        try {
            this.rootNode = MAPPER.readTree(responseBody);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse GraphQL response as JSON", e);
        }
    }

    // --- Core Accessors ---

    /**
     * Returns the raw Rest Assured response.
     */
    public Response getRawResponse() {
        return rawResponse;
    }

    /**
     * Returns the full response body as a string.
     */
    public String getBody() {
        return responseBody;
    }

    /**
     * Returns the HTTP status code.
     */
    public int getStatusCode() {
        return rawResponse.getStatusCode();
    }

    /**
     * Returns the response time in milliseconds.
     */
    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    /**
     * Returns response headers as a map.
     */
    public Map<String, String> getHeaders() {
        return rawResponse.getHeaders().asList().stream()
                .collect(Collectors.toMap(
                        io.restassured.http.Header::getName,
                        io.restassured.http.Header::getValue,
                        (v1, v2) -> v1
                ));
    }

    // --- Data Access ---

    /**
     * Returns the "data" portion of the GraphQL response as a JsonNode.
     */
    public JsonNode getData() {
        return rootNode != null ? rootNode.get("data") : null;
    }

    /**
     * Extracts a value from the response using a dot-separated JSON path.
     * Example: {@code getField("data.user.name")} returns the name string.
     *
     * @param dotPath dot-separated path (e.g., "data.user.name")
     * @return the value as a string, or null if not found
     */
    public String getField(String dotPath) {
        if (rootNode == null || dotPath == null) return null;
        String[] parts = dotPath.split("\\.");
        JsonNode current = rootNode;
        for (String part : parts) {
            if (current == null) return null;
            // Support array index notation: items[0]
            if (part.contains("[")) {
                String fieldName = part.substring(0, part.indexOf('['));
                int index = Integer.parseInt(part.substring(part.indexOf('[') + 1, part.indexOf(']')));
                current = current.get(fieldName);
                if (current != null && current.isArray()) {
                    current = current.get(index);
                } else {
                    return null;
                }
            } else {
                current = current.get(part);
            }
        }
        return current != null ? current.asText() : null;
    }

    /**
     * Extracts a value at the given JSON path using Rest Assured's JsonPath.
     *
     * @param jsonPath the JSON path expression
     * @param <T>      the expected return type
     * @return the extracted value
     */
    public <T> T extract(String jsonPath) {
        return rawResponse.jsonPath().get(jsonPath);
    }

    /**
     * Maps the "data" portion of the response to a POJO.
     *
     * @param clazz the target class
     * @param <T>   the target type
     * @return an instance of the target class
     */
    public <T> T mapDataTo(Class<T> clazz) {
        try {
            JsonNode data = getData();
            if (data == null) {
                throw new RuntimeException("No 'data' field in GraphQL response");
            }
            return MAPPER.treeToValue(data, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Failed to map GraphQL response data to " + clazz.getSimpleName(), e);
        }
    }

    /**
     * Maps the entire response body to a POJO.
     *
     * @param clazz the target class
     * @param <T>   the target type
     * @return an instance of the target class
     */
    public <T> T mapTo(Class<T> clazz) {
        try {
            return MAPPER.readValue(responseBody, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Failed to map GraphQL response to " + clazz.getSimpleName(), e);
        }
    }

    // --- Error Handling ---

    /**
     * Returns true if the response contains GraphQL errors.
     */
    public boolean hasErrors() {
        JsonNode errors = rootNode != null ? rootNode.get("errors") : null;
        return errors != null && errors.isArray() && errors.size() > 0;
    }

    /**
     * Parses and returns the list of GraphQL errors from the response.
     */
    public List<GraphQLError> getErrors() {
        JsonNode errors = rootNode != null ? rootNode.get("errors") : null;
        if (errors == null || !errors.isArray()) {
            return Collections.emptyList();
        }
        return StreamSupport.stream(errors.spliterator(), false)
                .map(GraphQLError::fromJsonNode)
                .collect(Collectors.toList());
    }

    /**
     * Returns the first error message, or null if no errors.
     */
    public String getFirstErrorMessage() {
        List<GraphQLError> errors = getErrors();
        return errors.isEmpty() ? null : errors.get(0).getMessage();
    }

    // --- Nested Error Model ---

    /**
     * Represents a single GraphQL error from the response.
     */
    public static class GraphQLError {
        private final String message;
        private final List<Map<String, Object>> locations;
        private final List<Object> path;
        private final Map<String, Object> extensions;

        public GraphQLError(String message, List<Map<String, Object>> locations,
                            List<Object> path, Map<String, Object> extensions) {
            this.message = message;
            this.locations = locations;
            this.path = path;
            this.extensions = extensions;
        }

        @SuppressWarnings("unchecked")
        public static GraphQLError fromJsonNode(JsonNode node) {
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
                return new GraphQLError(message, locations, path, extensions);
            } catch (Exception e) {
                return new GraphQLError(node.toString(), null, null, null);
            }
        }

        public String getMessage() { return message; }
        public List<Map<String, Object>> getLocations() { return locations; }
        public List<Object> getPath() { return path; }
        public Map<String, Object> getExtensions() { return extensions; }

        @Override
        public String toString() {
            return "GraphQLError{message='" + message + "'}";
        }
    }
}
