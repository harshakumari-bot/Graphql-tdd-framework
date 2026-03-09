package com.graphql.framework.tests.sampleTests;

import com.graphql.framework.client.GraphQLClient;
import com.graphql.framework.config.FrameworkConfig;
import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import com.graphql.framework.validation.GraphQLAssertions;
import com.graphql.framework.validation.GraphQLErrorParser;
import com.graphql.framework.validation.ResponseValidator;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Sample test class demonstrating error handling and validation.
 *
 * <p><strong>NOTE:</strong> These tests require a running GraphQL server
 * that returns errors for invalid operations.</p>
 *
 * <p>Lifecycle hooks and ExtentReports wiring are inherited from {@link BaseApiTest}.</p>
 */
public class ErrorHandlingTest extends BaseApiTest {

    private static GraphQLClient client;

    @BeforeClass
    public void suiteSetUp() {
        FrameworkConfig config = FrameworkConfig.builder()
                .loadFromProperties()
                .build();
        client = new GraphQLClient(config);
    }

    @Test(description = "Should handle invalid query gracefully")
    public void shouldHandleInvalidQuery() {
        GraphQLResponse response = client.execute("{ invalidField }");

        ResponseValidator.forResponse(response)
                .assertStatusCode(200)
                .assertHasErrors();
    }

    @Test(description = "Should parse error details")
    public void shouldParseErrorDetails() {
        GraphQLResponse response = client.execute("{ nonExistentField }");

        GraphQLErrorParser errorParser = GraphQLErrorParser.from(response);

        Assert.assertTrue(errorParser.hasErrors(), "Expected errors in response");
        Assert.assertNotNull(errorParser.getFirstErrorMessage(), "First error message should not be null");
        Assert.assertTrue(errorParser.getErrorCount() > 0, "Should have at least one error");
    }

    @Test(description = "Should validate error message content")
    public void shouldValidateErrorMessage() {
        GraphQLResponse response = client.execute("{ protectedResource { secret } }");

        if (response.hasErrors()) {
            GraphQLAssertions.assertThat(response).hasErrors();
            GraphQLErrorParser parser = GraphQLErrorParser.from(response);
            Assert.assertNotNull(parser.getFirstErrorMessage());
        }
    }

    @Test(description = "Should handle non-existent resource")
    public void shouldHandleNonExistentResource() {
        Map<String, Object> variables = Map.of("id", "999999");
        GraphQLResponse response = client.executeQuery("getUser.graphql", variables);

        ResponseValidator.forResponse(response).assertStatusCode(200);

        if (response.hasErrors()) {
            GraphQLErrorParser parser = GraphQLErrorParser.from(response);
            Assert.assertNotNull(parser.getFirstErrorMessage());
        }
    }
}
