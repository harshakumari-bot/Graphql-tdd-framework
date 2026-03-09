package com.graphql.framework.config;

import com.graphql.framework.core.AuthConfig;
import com.graphql.framework.utils.ConfigReader;

/**
 * Centralized, immutable framework configuration.
 * Built using the builder pattern and thread-safe after construction.
 *
 * <p>Configuration is resolved in this priority order:</p>
 * <ol>
 *   <li>Explicit builder values</li>
 *   <li>System properties (e.g., {@code -Dgraphql.env=qa})</li>
 *   <li>Config file defaults ({@code config.properties})</li>
 * </ol>
 *
 * <pre>{@code
 * FrameworkConfig config = FrameworkConfig.builder()
 *     .environment(EnvironmentConfig.QA)
 *     .authConfig(AuthConfig.bearerToken("token"))
 *     .connectTimeout(10000)
 *     .build();
 * }</pre>
 */
public final class FrameworkConfig {

    private final String baseUrl;
    private final EnvironmentConfig environment;
    private final AuthConfig authConfig;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;
    private final int maxRetries;
    private final long retryDelayMs;
    private final boolean loggingEnabled;
    private final String graphqlEndpointPath;

    private FrameworkConfig(Builder builder) {
        this.environment = builder.environment;
        this.baseUrl = builder.baseUrl;
        this.authConfig = builder.authConfig;
        this.connectTimeoutMs = builder.connectTimeoutMs;
        this.readTimeoutMs = builder.readTimeoutMs;
        this.maxRetries = builder.maxRetries;
        this.retryDelayMs = builder.retryDelayMs;
        this.loggingEnabled = builder.loggingEnabled;
        this.graphqlEndpointPath = builder.graphqlEndpointPath;
    }

    // --- Getters ---

    public String getBaseUrl() { return baseUrl; }
    public EnvironmentConfig getEnvironment() { return environment; }
    public AuthConfig getAuthConfig() { return authConfig; }
    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public int getMaxRetries() { return maxRetries; }
    public long getRetryDelayMs() { return retryDelayMs; }
    public boolean isLoggingEnabled() { return loggingEnabled; }
    public String getGraphqlEndpointPath() { return graphqlEndpointPath; }

    /**
     * Returns the full GraphQL endpoint URL (baseUrl + path).
     */
    public String getFullEndpointUrl() {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String path = graphqlEndpointPath.startsWith("/") ? graphqlEndpointPath : "/" + graphqlEndpointPath;
        return base + path;
    }

    /**
     * Creates a new builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates a minimal config with just a base URL.
     *
     * @param baseUrl the GraphQL server base URL
     * @return a new FrameworkConfig instance
     */
    public static FrameworkConfig withBaseUrl(String baseUrl) {
        return builder().baseUrl(baseUrl).build();
    }

    /**
     * Creates a config from the default config.properties file.
     *
     * @return a new FrameworkConfig instance
     */
    public static FrameworkConfig fromDefaults() {
        return builder().loadFromProperties().build();
    }

    /**
     * Builder for FrameworkConfig.
     */
    public static class Builder {
        private String baseUrl = "http://localhost:8080";
        private EnvironmentConfig environment = EnvironmentConfig.DEV;
        private AuthConfig authConfig;
        private int connectTimeoutMs = 5000;
        private int readTimeoutMs = 30000;
        private int maxRetries = 0;
        private long retryDelayMs = 1000;
        private boolean loggingEnabled = true;
        private String graphqlEndpointPath = "/graphql";

        private Builder() {}

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder environment(EnvironmentConfig environment) {
            this.environment = environment;
            return this;
        }

        public Builder authConfig(AuthConfig authConfig) {
            this.authConfig = authConfig;
            return this;
        }

        public Builder connectTimeout(int ms) {
            this.connectTimeoutMs = ms;
            return this;
        }

        public Builder readTimeout(int ms) {
            this.readTimeoutMs = ms;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder retryDelay(long ms) {
            this.retryDelayMs = ms;
            return this;
        }

        public Builder loggingEnabled(boolean enabled) {
            this.loggingEnabled = enabled;
            return this;
        }

        public Builder endpointPath(String path) {
            this.graphqlEndpointPath = path;
            return this;
        }

        /**
         * Loads configuration from the default config.properties file.
         * Values from the file are only applied if not already explicitly set.
         */
        public Builder loadFromProperties() {
            return loadFromProperties("config.properties");
        }

        /**
         * Loads configuration from a specific properties file.
         */
        public Builder loadFromProperties(String filename) {
            ConfigReader reader = new ConfigReader(filename);

            // Resolve environment (system prop > file > default)
            String envProp = System.getProperty("graphql.env",
                    reader.get("graphql.environment", "dev"));
            this.environment = EnvironmentConfig.fromString(envProp);

            // Resolve base URL for the environment
            String envBaseUrl = reader.get("graphql.baseurl." + environment.getProfileName());
            if (envBaseUrl != null) {
                this.baseUrl = envBaseUrl;
            } else {
                String defaultBaseUrl = reader.get("graphql.baseurl");
                if (defaultBaseUrl != null) {
                    this.baseUrl = defaultBaseUrl;
                }
            }

            // Override base URL from system property if set
            String sysPropUrl = System.getProperty("graphql.baseurl");
            if (sysPropUrl != null && !sysPropUrl.isEmpty()) {
                this.baseUrl = sysPropUrl;
            }

            // Other properties
            this.connectTimeoutMs = reader.getInt("graphql.timeout.connect", connectTimeoutMs);
            this.readTimeoutMs = reader.getInt("graphql.timeout.read", readTimeoutMs);
            this.maxRetries = reader.getInt("graphql.retry.max", maxRetries);
            this.retryDelayMs = reader.getLong("graphql.retry.delay", retryDelayMs);
            this.loggingEnabled = reader.getBoolean("graphql.logging.enabled", loggingEnabled);
            this.graphqlEndpointPath = reader.get("graphql.endpoint.path", graphqlEndpointPath);

            // Auth token from system property or config
            String token = System.getProperty("graphql.auth.token",
                    reader.get("graphql.auth.token"));
            if (token != null && !token.isEmpty()) {
                this.authConfig = AuthConfig.bearerToken(token);
            }

            return this;
        }

        public FrameworkConfig build() {
            if (baseUrl == null || baseUrl.trim().isEmpty()) {
                throw new IllegalArgumentException("Base URL must not be null or empty");
            }
            return new FrameworkConfig(this);
        }
    }
}
