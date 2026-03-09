package com.graphql.framework.tests.sampleTests;

import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import com.graphql.framework.validation.GraphQLAssertions;
import com.graphql.framework.validation.ResponseValidator;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Sample test class demonstrating GraphQL query execution using the framework.
 *
 * <p><strong>NOTE:</strong> These tests require a running GraphQL server.
 * Update the base URL in the config or via system properties before running.</p>
 *
 * <p>Lifecycle hooks and ExtentReports wiring are inherited from {@link BaseApiTest}.</p>
 *
 * <p>Run with: {@code mvn test -Dgraphql.baseurl=http://your-server/graphql}</p>
 */
public class UserQueryTest extends BaseApiTest {

    @Test(description = "Should fetch user by ID")
    public void shouldFetchUserById() {
        Map<String, Object> variables = new HashMap<>();
        variables.put("id", "1");

        GraphQLResponse response = client.executeQuery("getUser.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertFieldNotNull("data.user.id")
                .assertFieldNotNull("data.user.name")
                .assertFieldNotNull("data.user.email")
                .assertResponseTimeLessThan(5000);
    }

    @Test(description = "Should validate user field values",groups ={"smoke"} )
    public void shouldValidateUserFields() {
        Map<String, Object> variables = Map.of("id", "1");

        GraphQLResponse response = client.executeQuery("getUser.graphql", variables);

        GraphQLAssertions.assertThat(response)
                .hasData()
                .hasNoErrors()
                .statusCode(200)
                .fieldNotNull("data.user.name")
                .fieldNotNull("data.user.email");
    }

    @Test(description = "Should fetch paginated users list")
    public void shouldFetchUsersList() {
        Map<String, Object> variables = new HashMap<>();
        variables.put("limit", 10);
        variables.put("offset", 0);

        GraphQLResponse response = client.executeQuery("getUsers.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertDataKeyExists("users");
    }

    @Test(description = "Should execute inline query")
    public void shouldExecuteInlineQuery() {
        GraphQLResponse response = client.execute("{ users { id name email } }");

        GraphQLAssertions.assertThat(response)
                .statusCode(200)
                .hasData()
                .hasNoErrors();
    }

    @Test(description = "Should respond within 3 seconds")
    public void shouldRespondWithinThreeSeconds() {
        GraphQLResponse response = client.execute("{ users { id name } }");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertResponseTimeLessThan(3000);
    }
}
