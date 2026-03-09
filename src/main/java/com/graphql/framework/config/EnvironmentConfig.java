package com.graphql.framework.config;

/**
 * Enumerates supported environments for GraphQL endpoint configuration.
 * Each environment maps to a different base URL typically configured
 * in config.properties.
 */
public enum EnvironmentConfig {

    DEV("dev"),
    QA("qa"),
    STAGE("stage"),
    PROD("prod");

    private final String profileName;

    EnvironmentConfig(String profileName) {
        this.profileName = profileName;
    }

    public String getProfileName() {
        return profileName;
    }

    /**
     * Resolves an EnvironmentConfig from a string name (case-insensitive).
     *
     * @param name the environment name
     * @return the matching EnvironmentConfig
     * @throws IllegalArgumentException if no match found
     */
    public static EnvironmentConfig fromString(String name) {
        if (name == null || name.trim().isEmpty()) {
            return DEV; // default
        }
        for (EnvironmentConfig env : values()) {
            if (env.profileName.equalsIgnoreCase(name.trim())) {
                return env;
            }
        }
        throw new IllegalArgumentException("Unknown environment: " + name
                + ". Supported: dev, qa, stage, prod");
    }
}
