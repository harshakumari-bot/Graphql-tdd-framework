package com.graphql.framework.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.InputStream;
import java.util.Map;

/**
 * Loads test data from JSON files on the classpath or filesystem.
 *
 * <pre>{@code
 * // Load variables from a JSON file
 * Map<String, Object> vars = TestDataLoader.loadAsMap("testdata/userInput.json");
 *
 * // Load into a POJO
 * UserInput input = TestDataLoader.loadAs("testdata/userInput.json", UserInput.class);
 * }</pre>
 */
public final class TestDataLoader {

    private static final Logger log = LoggerFactory.getLogger(TestDataLoader.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TestDataLoader() {
        // utility class
    }

    /**
     * Loads a JSON file from the classpath and returns it as a Map.
     *
     * @param resourcePath the classpath resource path
     * @return a Map representation of the JSON
     */
    public static Map<String, Object> loadAsMap(String resourcePath) {
        try (InputStream input = TestDataLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new RuntimeException("Test data file not found: " + resourcePath);
            }
            return MAPPER.readValue(input, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to load test data from: " + resourcePath, e);
        }
    }

    /**
     * Loads a JSON file from the classpath into a POJO.
     *
     * @param resourcePath the classpath resource path
     * @param clazz        the target class
     * @param <T>          the target type
     * @return an instance of the target class
     */
    public static <T> T loadAs(String resourcePath, Class<T> clazz) {
        try (InputStream input = TestDataLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new RuntimeException("Test data file not found: " + resourcePath);
            }
            return MAPPER.readValue(input, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load test data from: " + resourcePath, e);
        }
    }

    /**
     * Loads a JSON file from the filesystem and returns it as a Map.
     *
     * @param filePath the absolute file path
     * @return a Map representation of the JSON
     */
    public static Map<String, Object> loadFromFile(String filePath) {
        try {
            return MAPPER.readValue(new File(filePath), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to load test data from file: " + filePath, e);
        }
    }

    /**
     * Converts a POJO to a Map for use as GraphQL variables.
     *
     * @param object the object to convert
     * @return a Map representation
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> toVariablesMap(Object object) {
        return MAPPER.convertValue(object, Map.class);
    }
}
