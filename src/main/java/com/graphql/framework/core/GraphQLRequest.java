package com.graphql.framework.core;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a GraphQL request containing a query/mutation string,
 * optional variables, and an optional operation name.
 *
 * <p>Uses the builder pattern for fluent construction:</p>
 * <pre>{@code
 * GraphQLRequest request = GraphQLRequest.builder()
 *     .query("query GetUser($id: ID!) { user(id: $id) { name email } }")
 *     .variable("id", "123")
 *     .operationName("GetUser")
 *     .build();
 * }</pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class GraphQLRequest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String query;
    private final Map<String, Object> variables;
    private final String operationName;
    private final GraphQLOperation operationType;

    private GraphQLRequest(Builder builder) {
        this.query = builder.query;
        this.variables = builder.variables.isEmpty()
                ? null
                : Collections.unmodifiableMap(new HashMap<>(builder.variables));
        this.operationName = builder.operationName;
        this.operationType = builder.operationType;
    }

    // --- Getters ---

    public String getQuery() {
        return query;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public String getOperationName() {
        return operationName;
    }

    public GraphQLOperation getOperationType() {
        return operationType;
    }

    /**
     * Serializes this request to a JSON string suitable for HTTP POST body.
     *
     * @return JSON representation of the GraphQL request
     */
    public String toJson() {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("query", query);
            if (variables != null && !variables.isEmpty()) {
                body.put("variables", variables);
            }
            if (operationName != null && !operationName.isEmpty()) {
                body.put("operationName", operationName);
            }
            return MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize GraphQL request to JSON", e);
        }
    }

    /**
     * Creates a new builder.
     *
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String toString() {
        return toJson();
    }

    /**
     * Builder for GraphQLRequest.
     */
    public static class Builder {
        private String query;
        private final Map<String, Object> variables = new HashMap<>();
        private String operationName;
        private GraphQLOperation operationType = GraphQLOperation.QUERY;

        private Builder() {}

        /**
         * Sets the GraphQL query or mutation string.
         */
        public Builder query(String query) {
            this.query = query;
            return this;
        }

        /**
         * Adds a single variable to the request.
         */
        public Builder variable(String key, Object value) {
            this.variables.put(key, value);
            return this;
        }

        /**
         * Sets all variables from a map.
         */
        public Builder variables(Map<String, Object> variables) {
            if (variables != null) {
                this.variables.putAll(variables);
            }
            return this;
        }

        /**
         * Sets the operation name.
         */
        public Builder operationName(String operationName) {
            this.operationName = operationName;
            return this;
        }

        /**
         * Sets the operation type (QUERY or MUTATION).
         */
        public Builder operationType(GraphQLOperation operationType) {
            this.operationType = operationType;
            return this;
        }

        /**
         * Builds the GraphQLRequest.
         *
         * @return a new GraphQLRequest instance
         * @throws IllegalArgumentException if query is null or empty
         */
        public GraphQLRequest build() {
            if (query == null || query.trim().isEmpty()) {
                throw new IllegalArgumentException("GraphQL query must not be null or empty");
            }
            return new GraphQLRequest(this);
        }
    }
}
