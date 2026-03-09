package com.graphql.framework.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.graphql.framework.core.GraphQLResponse;
import io.qameta.allure.Allure;
import org.testng.Assert;

/**
 * Fluent validation API for GraphQL responses.
 * Chains assertions for clean, readable test validation.
 * Each assertion logs a step to the active Allure test node.
 *
 * <pre>{@code
 * ResponseValidator.forResponse(response)
 *     .assertStatusCode(200)
 *     .assertNoErrors()
 *     .assertFieldEquals("data.user.name", "John")
 *     .assertFieldNotNull("data.user.id")
 *     .assertResponseTimeLessThan(2000);
 * }</pre>
 */
public class ResponseValidator {

    private final GraphQLResponse response;

    private ResponseValidator(GraphQLResponse response) {
        this.response = response;
    }

    /**
     * Creates a new validator for the given response.
     */
    public static ResponseValidator forResponse(GraphQLResponse response) {
        Assert.assertNotNull(response, "GraphQL response must not be null");
        return new ResponseValidator(response);
    }

    // --- Status Assertions ---

    /**
     * Asserts that the HTTP status code matches the expected value.
     */
    public ResponseValidator assertStatusCode(int expectedStatus) {
        Allure.step("Status code is " + expectedStatus);
        Assert.assertEquals(response.getStatusCode(), expectedStatus,
                "Expected HTTP status " + expectedStatus + " but got " + response.getStatusCode());
        return this;
    }

    /**
     * Asserts that the HTTP status code is 200 (OK).
     */
    public ResponseValidator assertSuccess() {
        return assertStatusCode(200);
    }

    // --- Error Assertions ---

    /**
     * Asserts that the response contains no GraphQL errors.
     */
    public ResponseValidator assertNoErrors() {
        Allure.step("No GraphQL errors present");
        Assert.assertFalse(response.hasErrors(),
                "Expected no GraphQL errors but found: " + response.getErrors());
        return this;
    }

    /**
     * Asserts that the response contains GraphQL errors.
     */
    public ResponseValidator assertHasErrors() {
        Allure.step("GraphQL errors are present");
        Assert.assertTrue(response.hasErrors(), "Expected GraphQL errors but found none");
        return this;
    }

    /**
     * Asserts that the response contains an error with the expected message.
     */
    public ResponseValidator assertErrorMessageContains(String expectedMessage) {
        Allure.step("Error message contains: " + expectedMessage);
        Assert.assertTrue(response.hasErrors(), "Expected errors but none found");
        boolean found = response.getErrors().stream()
                .anyMatch(e -> e.getMessage() != null && e.getMessage().contains(expectedMessage));
        Assert.assertTrue(found, "No error message containing '" + expectedMessage + "' found. "
                + "Actual errors: " + response.getErrors());
        return this;
    }

    // --- Field Assertions ---

    /**
     * Asserts that a field at the given dot-path equals the expected value.
     */
    public ResponseValidator assertFieldEquals(String path, String expectedValue) {
        Allure.step("Field '" + path + "' equals '" + expectedValue + "'");
        String actual = response.getField(path);
        Assert.assertEquals(actual, expectedValue,
                "Expected field '" + path + "' to be '" + expectedValue + "' but was '" + actual + "'");
        return this;
    }

    /**
     * Asserts that a field at the given dot-path is not null.
     */
    public ResponseValidator assertFieldNotNull(String path) {
        Allure.step("Field '" + path + "' is not null");
        Assert.assertNotNull(response.getField(path),
                "Expected field '" + path + "' to be present but it was null");
        return this;
    }

    /**
     * Asserts that a field at the given dot-path is null (absent).
     */
    public ResponseValidator assertFieldNull(String path) {
        Allure.step("Field '" + path + "' is null");
        Assert.assertNull(response.getField(path),
                "Expected field '" + path + "' to be null but it was present");
        return this;
    }

    /**
     * Asserts that a field at the given dot-path contains the expected substring.
     */
    public ResponseValidator assertFieldContains(String path, String expected) {
        Allure.step("Field '" + path + "' contains '" + expected + "'");
        String actual = response.getField(path);
        Assert.assertNotNull(actual, "Field '" + path + "' is null");
        Assert.assertTrue(actual.contains(expected),
                "Expected field '" + path + "' to contain '" + expected + "' but was '" + actual + "'");
        return this;
    }

    // --- Data Assertions ---

    /**
     * Asserts that the "data" field is present in the response.
     */
    public ResponseValidator assertHasData() {
        Allure.step("Response contains data");
        Assert.assertNotNull(response.getData(), "Expected 'data' field in response but it was null");
        return this;
    }

    /**
     * Asserts that a specific data key exists.
     */
    public ResponseValidator assertDataKeyExists(String key) {
        Allure.step("Data key '" + key + "' exists");
        JsonNode data = response.getData();
        Assert.assertNotNull(data, "Response data is null");
        Assert.assertNotNull(data.get(key),
                "Expected key '" + key + "' in data but it was not found");
        return this;
    }

    // --- Schema Assertions ---

    /**
     * Validates the response body against a JSON Schema file on the classpath.
     *
     * @param schemaResource classpath path to the JSON schema file
     *                       (e.g., {@code "schemas/country-response.json"})
     * @throws AssertionError if the response does not conform to the schema
     */
    public ResponseValidator assertMatchesSchema(String schemaResource) {
        Allure.step("Validating response against schema: " + schemaResource);
        JsonSchemaValidator.validate(response.getBody(), schemaResource);
        return this;
    }

    // --- Performance Assertions ---

    /**
     * Asserts that the response time is less than the specified threshold.
     *
     * @param maxTimeMs maximum acceptable response time in milliseconds
     */
    public ResponseValidator assertResponseTimeLessThan(long maxTimeMs) {
        long actual = response.getResponseTimeMs();
        Assert.assertTrue(actual < maxTimeMs,
                "Expected response time < " + maxTimeMs + "ms but was " + actual + "ms");
        Allure.step("Response time: " + actual + "ms (threshold: " + maxTimeMs + "ms)");
        return this;
    }

    /**
     * Returns the underlying response for further custom assertions.
     */
    public GraphQLResponse getResponse() {
        return response;
    }
}
