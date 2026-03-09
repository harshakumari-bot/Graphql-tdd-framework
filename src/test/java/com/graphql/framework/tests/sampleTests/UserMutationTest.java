package com.graphql.framework.tests.sampleTests;

import com.graphql.framework.client.GraphQLClient;
import com.graphql.framework.config.FrameworkConfig;
import com.graphql.framework.core.AuthConfig;
import com.graphql.framework.core.GraphQLRequest;
import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import com.graphql.framework.validation.GraphQLAssertions;
import com.graphql.framework.validation.ResponseValidator;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Sample test class demonstrating GraphQL mutation execution.
 *
 * <p><strong>NOTE:</strong> These tests require a running GraphQL server.
 * Update the base URL in the config or via system properties before running.</p>
 *
 * <p>Lifecycle hooks and ExtentReports wiring are inherited from {@link BaseApiTest}.</p>
 */
public class UserMutationTest extends BaseApiTest {

    private static GraphQLClient client;

    @BeforeClass
    public void suiteSetUp() {
        FrameworkConfig config = FrameworkConfig.builder()
                .loadFromProperties()
                .authConfig(AuthConfig.builder()
                        .bearerToken("test-auth-token")
                        .header("X-Request-Source", "test-framework")
                        .build())
                .build();
        client = new GraphQLClient(config);
    }

    @Test(description = "Should create a new user")
    public void shouldCreateUser() {
        Map<String, Object> variables = new HashMap<>();
        variables.put("name", "John Doe");
        variables.put("email", "john.doe@example.com");
        variables.put("role", "USER");

        GraphQLResponse response = client.executeMutation("createUser.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertFieldNotNull("data.createUser.id")
                .assertFieldEquals("data.createUser.name", "John Doe")
                .assertFieldEquals("data.createUser.email", "john.doe@example.com");
    }

    @Test(description = "Should update an existing user")
    public void shouldUpdateUser() {
        Map<String, Object> variables = Map.of(
                "id", "1",
                "name", "Jane Doe Updated",
                "email", "jane.updated@example.com"
        );

        GraphQLResponse response = client.executeMutation("updateUser.graphql", variables);

        GraphQLAssertions.assertThat(response)
                .statusCode(200)
                .hasData()
                .hasNoErrors()
                .fieldEquals("data.updateUser.name", "Jane Doe Updated");
    }

    @Test(description = "Should execute inline mutation with variables")
    public void shouldExecuteInlineMutation() {
        String mutation = "mutation CreateUser($name: String!, $email: String!) { "
                + "createUser(input: { name: $name, email: $email }) { id name email } }";

        GraphQLResponse response = client.execute(mutation, Map.of(
                "name", "Inline User",
                "email", "inline@example.com"
        ));

        GraphQLAssertions.assertThat(response)
                .statusCode(200)
                .hasData();
    }

    @Test(description = "Should create user using request builder")
    public void shouldCreateUserWithRequestBuilder() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("mutation CreateUser($name: String!, $email: String!) { "
                        + "createUser(input: { name: $name, email: $email }) { id name email } }")
                .variable("name", "Builder User")
                .variable("email", "builder@example.com")
                .operationName("CreateUser")
                .build();

        GraphQLResponse response = client.execute(request);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertHasData();
    }
}
