package com.graphql.framework.validation;

import com.graphql.framework.core.GraphQLResponse;

import org.testng.Assert;

/**
 * Custom assertion DSL for GraphQL responses.
 * Provides a fluent, expressive API for GraphQL-specific assertions.
 *
 * <pre>{@code
 * GraphQLAssertions.assertThat(response)
 *     .hasData()
 *     .hasNoErrors()
 *     .fieldEquals("data.user.name", "John")
 *     .fieldNotNull("data.user.id")
 *     .responseTimeLessThan(2000);
 * }</pre>
 */
public final class GraphQLAssertions {

    private GraphQLAssertions() {
        // utility class — use static entry point
    }

    /**
     * Entry point for the assertion DSL.
     *
     * @param response the GraphQL response to assert against
     * @return a new Assertion instance
     */
    public static Assertion assertThat(GraphQLResponse response) {
        Assert.assertNotNull(response, "GraphQL response must not be null");
        return new Assertion(response);
    }

    /**
     * Fluent assertion chain for a GraphQL response.
     */
    public static class Assertion {
        private final GraphQLResponse response;

        private Assertion(GraphQLResponse response) {
            this.response = response;
        }

        /**
         * Asserts that the response contains a "data" field.
         */
        public Assertion hasData() {
            Assert.assertNotNull(response.getData(),
                    "Expected response to contain 'data' but it was null");
            return this;
        }

        /**
         * Asserts that no GraphQL errors are present.
         */
        public Assertion hasNoErrors() {
            Assert.assertFalse(response.hasErrors(),
                    "Expected no errors but found: " + response.getErrors());
            return this;
        }

        /**
         * Asserts that GraphQL errors are present.
         */
        public Assertion hasErrors() {
            Assert.assertTrue(response.hasErrors(),
                    "Expected errors but none found");
            return this;
        }

        /**
         * Asserts that a specific number of errors are present.
         */
        public Assertion hasErrorCount(int expectedCount) {
            Assert.assertEquals(response.getErrors().size(), expectedCount,
                    "Expected " + expectedCount + " errors but found " + response.getErrors().size());
            return this;
        }

        /**
         * Asserts that a field equals the expected value.
         */
        public Assertion fieldEquals(String path, String expected) {
            String actual = response.getField(path);
            Assert.assertEquals(actual, expected,
                    "Expected field '" + path + "' = '" + expected + "' but was '" + actual + "'");
            return this;
        }

        /**
         * Asserts that a field is not null.
         */
        public Assertion fieldNotNull(String path) {
            Assert.assertNotNull(response.getField(path),
                    "Expected field '" + path + "' to be present but was null");
            return this;
        }

        /**
         * Asserts that a field is null/absent.
         */
        public Assertion fieldNull(String path) {
            Assert.assertNull(response.getField(path),
                    "Expected field '" + path + "' to be null but it was present");
            return this;
        }

        /**
         * Asserts that a field contains the expected substring.
         */
        public Assertion fieldContains(String path, String substring) {
            String actual = response.getField(path);
            Assert.assertNotNull(actual, "Field '" + path + "' is null");
            Assert.assertTrue(actual.contains(substring),
                    "Expected field '" + path + "' to contain '" + substring + "' but was '" + actual + "'");
            return this;
        }

        /**
         * Asserts the HTTP status code.
         */
        public Assertion statusCode(int expected) {
            Assert.assertEquals(response.getStatusCode(), expected,
                    "Expected status " + expected + " but got " + response.getStatusCode());
            return this;
        }

        /**
         * Asserts that the response time is below the threshold.
         */
        public Assertion responseTimeLessThan(long maxMs) {
            long actual = response.getResponseTimeMs();
            Assert.assertTrue(actual < maxMs,
                    "Expected response time < " + maxMs + "ms but was " + actual + "ms");
            return this;
        }

        /**
         * Asserts an error message contains the expected text.
         */
        public Assertion errorMessageContains(String text) {
            Assert.assertTrue(response.hasErrors(), "Expected errors but none found");
            boolean found = response.getErrors().stream()
                    .anyMatch(e -> e.getMessage() != null && e.getMessage().contains(text));
            Assert.assertTrue(found, "No error containing '" + text + "' found");
            return this;
        }

        /**
         * Validates the response body against a JSON Schema file on the classpath.
         *
         * @param schemaResource classpath path to the JSON schema file
         *                       (e.g., {@code "schemas/country-response.json"})
         * @throws AssertionError if the response does not conform to the schema
         */
        public Assertion matchesSchema(String schemaResource) {
            JsonSchemaValidator.validate(response.getBody(), schemaResource);
            return this;
        }

        /**
         * Returns the response for further custom assertions.
         */
        public GraphQLResponse getResponse() {
            return response;
        }
    }
}
