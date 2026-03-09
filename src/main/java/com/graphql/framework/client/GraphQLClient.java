package com.graphql.framework.client;

import com.graphql.framework.config.FrameworkConfig;
import com.graphql.framework.core.GraphQLOperation;
import com.graphql.framework.core.GraphQLRequest;
import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.utils.QueryFileReader;
import io.qameta.allure.Allure;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;

/**
 * The primary API for executing GraphQL queries and mutations.
 * Orchestrates request building, HTTP execution, retry logic,
 * response wrapping, and Allure step logging.
 *
 * <pre>{@code
 * FrameworkConfig config = FrameworkConfig.builder()
 *     .baseUrl("https://api.example.com")
 *     .authConfig(AuthConfig.bearerToken("token"))
 *     .maxRetries(2)
 *     .build();
 * GraphQLClient client = new GraphQLClient(config);
 *
 * GraphQLResponse response = client.executeQuery("getUser.graphql", Map.of("id", "123"));
 * GraphQLResponse response = client.execute("{ users { id name } }");
 * }</pre>
 */
public class GraphQLClient {

    private static final Logger log = LoggerFactory.getLogger(GraphQLClient.class);

    private final FrameworkConfig config;
    private final RestAssuredHttpClient httpClient;
    private final RetryHandler retryHandler;

    /**
     * Creates a new GraphQLClient with the given configuration.
     *
     * @param config the framework configuration
     */
    public GraphQLClient(FrameworkConfig config) {
        this.config = config;
        this.httpClient = new RestAssuredHttpClient(config);
        this.retryHandler = new RetryHandler(config.getMaxRetries(), config.getRetryDelayMs());
    }

    /**
     * Creates a GraphQLClient with a simple base URL.
     *
     * @param baseUrl the GraphQL server base URL
     */
    public GraphQLClient(String baseUrl) {
        this(FrameworkConfig.withBaseUrl(baseUrl));
    }

    // --- Query Execution ---

    /**
     * Executes a GraphQL query loaded from a .graphql file on the classpath.
     *
     * @param queryFile the query filename (e.g., "getUser.graphql")
     * @param variables the query variables
     * @return the GraphQL response
     */
    public GraphQLResponse executeQuery(String queryFile, Map<String, Object> variables) {
        Allure.step("Executing GraphQL query: " + queryFile);
        String query = QueryFileReader.readQuery(queryFile);
        return executeOperation(query, variables, GraphQLOperation.QUERY, queryFile);
    }

    /**
     * Executes a GraphQL query with no variables.
     *
     * @param queryFile the query filename
     * @return the GraphQL response
     */
    public GraphQLResponse executeQuery(String queryFile) {
        return executeQuery(queryFile, Collections.emptyMap());
    }

    // --- Mutation Execution ---

    /**
     * Executes a GraphQL mutation loaded from a .graphql file on the classpath.
     *
     * @param mutationFile the mutation filename (e.g., "createUser.graphql")
     * @param variables    the mutation variables
     * @return the GraphQL response
     */
    public GraphQLResponse executeMutation(String mutationFile, Map<String, Object> variables) {
        Allure.step("Executing GraphQL mutation: " + mutationFile);
        log.info("Executing mutation: {}", mutationFile);
        String mutation = QueryFileReader.readMutation(mutationFile);
        return executeOperation(mutation, variables, GraphQLOperation.MUTATION, mutationFile);
    }

    /**
     * Executes a GraphQL mutation with no variables.
     *
     * @param mutationFile the mutation filename
     * @return the GraphQL response
     */
    public GraphQLResponse executeMutation(String mutationFile) {
        return executeMutation(mutationFile, Collections.emptyMap());
    }

    // --- Inline Execution ---

    /**
     * Executes an inline GraphQL query string.
     *
     * @param query     the GraphQL query string
     * @param variables the query variables
     * @return the GraphQL response
     */
    public GraphQLResponse execute(String query, Map<String, Object> variables) {
        return executeOperation(query, variables, GraphQLOperation.QUERY, "inline");
    }

    /**
     * Executes an inline GraphQL query with no variables.
     *
     * @param query the GraphQL query string
     * @return the GraphQL response
     */
    public GraphQLResponse execute(String query) {
        return execute(query, Collections.emptyMap());
    }

    /**
     * Executes a pre-built {@link GraphQLRequest}.
     *
     * @param request the GraphQL request
     * @return the GraphQL response
     */
    public GraphQLResponse execute(GraphQLRequest request) {
        String requestJson = request.toJson();
        log.info("Executing GraphQL request");
        log.debug("Request body: {}", requestJson);

        Response rawResponse = retryHandler.execute(() -> httpClient.post(requestJson));

        GraphQLResponse response = new GraphQLResponse(rawResponse);
        Allure.step("Response: HTTP " + response.getStatusCode() + " in " + response.getResponseTimeMs() + "ms");
        return response;
    }

    // --- Internal ---

    private GraphQLResponse executeOperation(String queryString, Map<String, Object> variables,
                                              GraphQLOperation operation, String operationName) {
        log.info("Executing {} operation: {}", operation.getOperationType(), operationName);

        GraphQLRequest request = GraphQLRequest.builder()
                .query(queryString)
                .variables(variables)
                .operationType(operation)
                .build();

        return execute(request);
    }

    /**
     * Returns the underlying configuration.
     */
    public FrameworkConfig getConfig() {
        return config;
    }
}
