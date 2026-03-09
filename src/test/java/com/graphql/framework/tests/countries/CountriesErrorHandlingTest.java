package com.graphql.framework.tests.countries;

import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import io.qameta.allure.Allure;
import com.graphql.framework.validation.GraphQLErrorParser;
import com.graphql.framework.validation.ResponseValidator;
import io.qameta.allure.Step;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Proof-of-concept error handling tests against the public Countries GraphQL API.
 * Endpoint: https://countries.trevorblades.com/graphql
 *
 * <p>Client initialisation and lifecycle hooks (setUp, tearDown) are inherited
 * from {@link BaseApiTest}. Allure reporting is handled by the global listener
 * registered in {@code testng.xml}.</p>
 *
 * <p>Run with: {@code mvn test -Dtest=CountriesErrorHandlingTest}</p>
 */
public class CountriesErrorHandlingTest extends BaseApiTest {

    // =========================================================================
    // Invalid Field
    // =========================================================================

    @Test(description = "Should return an error for a non-existent field", groups = {"smoke1", "regression"})
    public void shouldReturnErrorForNonExistentField() {
        GraphQLResponse response = client.execute(
                "{ country(code: \"US\") { nonExistentField } }");
        ResponseValidator.forResponse(response)
                .assertStatusCode(200)
                .assertHasErrors();

        Allure.step("Error received: " + response.getFirstErrorMessage());
    }

    // =========================================================================
    // Malformed Query Syntax
    // =========================================================================

    @Test(description = "Should return a parse error for malformed query syntax", groups = {"regression"})
    public void shouldReturnErrorForMalformedSyntax() {
        GraphQLResponse response = client.execute("{ this is not valid graphql !!!}");

        ResponseValidator.forResponse(response)
                .assertStatusCode(400)
                .assertHasErrors();

        GraphQLErrorParser parser = GraphQLErrorParser.from(response);
        Assert.assertTrue(parser.hasErrors(), "Should have at least one parse error");
        Assert.assertNotNull(parser.getFirstErrorMessage(), "Error message should not be null");
        Assert.assertFalse(parser.getFirstErrorMessage().isEmpty(), "Error message should not be blank");

        Allure.step("Parse error: " + parser.getFirstErrorMessage());
    }

    // =========================================================================
    // Unknown Country Code — null data, not an error
    // =========================================================================

    @Test(description = "Should return null data for an unknown country code", groups = {"regression"})
    public void shouldReturnNullDataForUnknownCountryCode() {
        Map<String, Object> variables = Map.of("code", "XX");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors();

        Assert.assertNull(response.getField("data.country.name"),
                "An unknown country code should return null, not a name");

        Allure.step("Confirmed: unknown code 'XX' returns null data (no error)");
    }

    // =========================================================================
    // GraphQLErrorParser — detailed error inspection
    // =========================================================================

    @Test(description = "Should parse error count and message from an invalid field query", groups = {"regression"})
    public void shouldParseErrorDetailsFromInvalidQuery() {
        GraphQLResponse response = client.execute("{ invalidTopLevelField }");

        GraphQLErrorParser parser = GraphQLErrorParser.from(response);

        Assert.assertTrue(parser.hasErrors(), "Expected errors for an invalid field");
        Assert.assertTrue(parser.getErrorCount() >= 1, "Should have at least one error");
        Assert.assertNotNull(parser.getFirstErrorMessage(), "First error message should not be null");
        Assert.assertFalse(parser.getFirstErrorMessage().isEmpty(), "Error message should not be blank");

        parser.getAllErrorMessages().forEach(msg ->
                Allure.step("GraphQL Error: " + msg));
    }

    // =========================================================================
    // Missing Required Variable
    // =========================================================================

    @Test(description = "Should return an error when a required variable is omitted", groups = {"regression"})
    public void shouldReturnErrorWhenRequiredVariableIsMissing() {
        GraphQLResponse response = client.execute(
                "query GetCountry($code: ID!) { country(code: $code) { name } }");

        ResponseValidator.forResponse(response)
                .assertStatusCode(400)
                .assertHasErrors();

        Allure.step("Variable coercion error: " + response.getFirstErrorMessage());
    }

    // =========================================================================
    // HTTP 200 contract for GraphQL errors
    // =========================================================================

    @Test(description = "Should always return HTTP 200 even when GraphQL errors are present", groups = {"smoke", "regression"})
    public void shouldAlwaysReturnHttp200ForGraphQLErrors() {
        GraphQLResponse response = client.execute(
                "{ country(code: \"AU\") { doesNotExist } }");

        Assert.assertEquals(response.getStatusCode(), 200,
                "GraphQL errors should be wrapped in HTTP 200, not a 4xx/5xx");
        Assert.assertTrue(response.hasErrors(),
                "Response should contain GraphQL errors for the invalid field");

        Allure.step("HTTP status: " + response.getStatusCode() + " | Errors present: " + response.hasErrors());
    }
}
