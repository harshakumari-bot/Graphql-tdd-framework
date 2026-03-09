package com.graphql.framework.client;

import com.graphql.framework.config.FrameworkConfig;
import com.graphql.framework.core.AuthConfig;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Wraps Rest Assured to provide centralized HTTP execution for GraphQL requests.
 * Handles content types, authentication, logging, timeout configuration,
 * and AllureReports filter integration.
 *
 * <p>This class is thread-safe when used with an immutable {@link FrameworkConfig}.</p>
 */
public class RestAssuredHttpClient {

    private static final Logger log = LoggerFactory.getLogger(RestAssuredHttpClient.class);

    private final FrameworkConfig config;
    private final AllureRestAssured allureFilter = new AllureRestAssured();

    /**
     * Creates a new RestAssuredHttpClient with the given configuration.
     *
     * @param config the framework configuration
     */
    public RestAssuredHttpClient(FrameworkConfig config) {
        this.config = config;
    }

    /**
     * Sends a POST request to the GraphQL endpoint with the given JSON body.
     *
     * @param requestJson the serialized GraphQL request JSON
     * @return the Rest Assured Response
     */
    public Response post(String requestJson) {
        return post(requestJson, null);
    }

    /**
     * Sends a POST request with additional headers.
     *
     * @param requestJson       the serialized GraphQL request JSON
     * @param additionalHeaders optional additional headers
     * @return the Rest Assured Response
     */
    public Response post(String requestJson, Map<String, String> additionalHeaders) {
        String url = config.getFullEndpointUrl();
        log.debug("Sending GraphQL request to: {}", url);

        RequestSpecification spec = RestAssured.given()
                .config(buildRestAssuredConfig())
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .filter(allureFilter);

        // Apply logging if enabled
        if (config.isLoggingEnabled()) {
            spec = spec.log().all();
        }

        // Apply authentication headers
        AuthConfig authConfig = config.getAuthConfig();
        if (authConfig != null) {
            Map<String, String> authHeaders = authConfig.getAllHeaders();
            for (Map.Entry<String, String> entry : authHeaders.entrySet()) {
                spec = spec.header(entry.getKey(), entry.getValue());
            }
        }

        // Apply additional headers
        if (additionalHeaders != null) {
            for (Map.Entry<String, String> entry : additionalHeaders.entrySet()) {
                spec = spec.header(entry.getKey(), entry.getValue());
            }
        }

        spec = spec.body(requestJson);

        Response response = spec.when().post(url);

        if (config.isLoggingEnabled()) {
            response.then().log().all();
        }

        log.debug("Received response: status={}, time={}ms",
                response.getStatusCode(), response.getTime());
        return response;
    }

    /**
     * Builds Rest Assured configuration with timeouts.
     */
    private RestAssuredConfig buildRestAssuredConfig() {
        return RestAssuredConfig.config()
                .httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", config.getConnectTimeoutMs())
                        .setParam("http.socket.timeout", config.getReadTimeoutMs()));
    }
}
