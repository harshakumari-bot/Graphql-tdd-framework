package com.graphql.framework.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Holds authentication configuration for GraphQL requests.
 * Supports bearer token authentication and custom headers.
 *
 * <p>This class is immutable and thread-safe.</p>
 *
 * <pre>{@code
 * AuthConfig auth = AuthConfig.bearerToken("my-jwt-token");
 * AuthConfig auth = AuthConfig.builder()
 *     .bearerToken("my-jwt-token")
 *     .header("X-Custom", "value")
 *     .build();
 * }</pre>
 */
public final class AuthConfig {

    private final String bearerToken;
    private final Map<String, String> customHeaders;

    private AuthConfig(Builder builder) {
        this.bearerToken = builder.bearerToken;
        this.customHeaders = Collections.unmodifiableMap(new HashMap<>(builder.customHeaders));
    }

    /**
     * Creates an AuthConfig with only a bearer token.
     *
     * @param token the bearer token
     * @return a new AuthConfig instance
     */
    public static AuthConfig bearerToken(String token) {
        return builder().bearerToken(token).build();
    }

    /**
     * Fetches a bearer token from an OAuth2 token endpoint using the client
     * credentials grant and returns an AuthConfig pre-loaded with that token.
     *
     * @param tokenUrl     the OAuth2 token endpoint URL
     * @param clientId     the client ID
     * @param clientSecret the client secret
     * @return a new AuthConfig whose bearer token is the fetched access_token
     * @throws IllegalStateException if the token request fails or the response
     *                               does not contain an access_token field
     */
    public static AuthConfig fromOAuth2(String tokenUrl, String clientId, String clientSecret) {
        return fromOAuth2(tokenUrl, clientId, clientSecret, null);
    }

    /**
     * Fetches a bearer token from an OAuth2 token endpoint using the client
     * credentials grant (with an optional scope) and returns an AuthConfig
     * pre-loaded with that token.
     *
     * @param tokenUrl     the OAuth2 token endpoint URL
     * @param clientId     the client ID
     * @param clientSecret the client secret
     * @param scope        the requested scope, or {@code null} to omit
     * @return a new AuthConfig whose bearer token is the fetched access_token
     * @throws IllegalStateException if the token request fails or the response
     *                               does not contain an access_token field
     */
    public static AuthConfig fromOAuth2(String tokenUrl, String clientId, String clientSecret, String scope) {
        try {
            StringBuilder body = new StringBuilder("grant_type=client_credentials");
            body.append("&client_id=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8));
            body.append("&client_secret=").append(URLEncoder.encode(clientSecret, StandardCharsets.UTF_8));
            if (scope != null && !scope.isEmpty()) {
                body.append("&scope=").append(URLEncoder.encode(scope, StandardCharsets.UTF_8));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(tokenUrl))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "OAuth2 token request failed [HTTP " + response.statusCode() + "]: " + response.body());
            }

            JsonNode json = new ObjectMapper().readTree(response.body());
            JsonNode tokenNode = json.get("access_token");
            if (tokenNode == null || tokenNode.isNull()) {
                throw new IllegalStateException(
                        "OAuth2 response did not contain 'access_token': " + response.body());
            }

            return bearerToken(tokenNode.asText());
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to fetch OAuth2 token from " + tokenUrl, e);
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

    public String getBearerToken() {
        return bearerToken;
    }

    public boolean hasBearerToken() {
        return bearerToken != null && !bearerToken.isEmpty();
    }

    public Map<String, String> getCustomHeaders() {
        return customHeaders;
    }

    /**
     * Returns all headers including the Authorization header if a bearer token is set.
     *
     * @return unmodifiable map of all headers
     */
    public Map<String, String> getAllHeaders() {
        Map<String, String> allHeaders = new HashMap<>(customHeaders);
        if (hasBearerToken()) {
            allHeaders.put("Authorization", "Bearer " + bearerToken);
        }
        return Collections.unmodifiableMap(allHeaders);
    }

    /**
     * Builder for AuthConfig.
     */
    public static class Builder {
        private String bearerToken;
        private final Map<String, String> customHeaders = new HashMap<>();

        private Builder() {}

        public Builder bearerToken(String token) {
            this.bearerToken = token;
            return this;
        }

        public Builder header(String name, String value) {
            this.customHeaders.put(name, value);
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            this.customHeaders.putAll(headers);
            return this;
        }

        public AuthConfig build() {
            return new AuthConfig(this);
        }
    }
}
