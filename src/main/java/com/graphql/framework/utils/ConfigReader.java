package com.graphql.framework.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads configuration values from .properties files on the classpath.
 * Supports typed access with default values.
 *
 * <pre>{@code
 * ConfigReader reader = new ConfigReader("config.properties");
 * String url = reader.get("graphql.baseurl", "http://localhost:8080");
 * int timeout = reader.getInt("graphql.timeout", 5000);
 * }</pre>
 */
public class ConfigReader {

    private static final Logger log = LoggerFactory.getLogger(ConfigReader.class);
    private final Properties properties;

    /**
     * Loads properties from a classpath resource.
     *
     * @param filename the properties file name (e.g., "config.properties")
     */
    public ConfigReader(String filename) {
        this.properties = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(filename)) {
            if (input != null) {
                properties.load(input);
                log.debug("Loaded configuration from {}", filename);
            } else {
                log.warn("Configuration file '{}' not found on classpath. Using defaults.", filename);
            }
        } catch (IOException e) {
            log.error("Error loading configuration file '{}'", filename, e);
        }
    }

    /**
     * Gets a property value, or null if not found.
     */
    public String get(String key) {
        return properties.getProperty(key);
    }

    /**
     * Gets a property value with a default.
     */
    public String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    /**
     * Gets a property as an integer, with a default.
     */
    public int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("Invalid integer value for '{}': '{}'. Using default: {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Gets a property as a long, with a default.
     */
    public long getLong(String key, long defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) return defaultValue;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            log.warn("Invalid long value for '{}': '{}'. Using default: {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Gets a property as a boolean, with a default.
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) return defaultValue;
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Returns all loaded properties.
     */
    public Properties getAllProperties() {
        return new Properties(properties);
    }
}
